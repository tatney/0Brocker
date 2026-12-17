-- Private keys and plaintext call keys never enter this database.
create table public.chat_devices (
 user_id uuid not null references auth.users(id),
 device_id text not null check(device_id ~ '^[0-9a-f]{64}$'),
 public_key text not null check(length(public_key) between 50 and 16000),
 active boolean not null default true,
 created_at timestamptz not null default now(),
 primary key(user_id,device_id), unique(device_id)
);
alter table public.chat_devices enable row level security;
revoke all on public.chat_devices from anon,authenticated;

create function public.register_chat_device(p_device text,p_public_key text) returns void
language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if auth.uid() is null then raise exception 'Sign in required';end if;
 perform pg_advisory_xact_lock(hashtext(auth.uid()::text));
 if exists(select 1 from chat_devices where user_id=auth.uid() and device_id=p_device) then
  if not exists(select 1 from chat_devices where user_id=auth.uid() and device_id=p_device and public_key=p_public_key and active) then raise exception 'Device revoked or key changed';end if;
  return;
 end if;
 if (select count(*) from chat_devices where user_id=auth.uid() and active)>=5 then raise exception 'Revoke an old device before enrolling another';end if;
 insert into chat_devices(user_id,device_id,public_key) values(auth.uid(),p_device,p_public_key);
end $$;
create function public.revoke_chat_device(p_device text) returns void language sql security definer set search_path=public,pg_temp as $$
 update chat_devices set active=false where user_id=auth.uid() and device_id=p_device;
$$;
create function public.conversation_devices(p_conversation bigint) returns setof public.chat_devices
language plpgsql stable security definer set search_path=public,pg_temp as $$
begin
 if auth.uid() is null or not conversation_participant(p_conversation) then raise exception 'Participant access required';end if;
 return query select d.* from chat_devices d join conversations c on d.user_id in(c.customer_id,c.owner_id)
 where c.id=p_conversation order by d.user_id,d.device_id;
end $$;

alter table public.messages add column encrypted_nonce uuid;
create unique index messages_encrypted_nonce on public.messages(conversation_id,sender_id,encrypted_nonce) where encrypted_nonce is not null;

-- Validate the public envelope without inspecting plaintext. Cryptographic signature verification is client-side.
create function public.validate_chat_envelope(p_conversation bigint,p_purpose text,p_envelope text) returns uuid
language plpgsql stable security definer set search_path=public,pg_temp as $$
declare outer_json jsonb; payload jsonb; nonce uuid; expected integer;
begin
 if auth.uid() is null or not conversation_participant(p_conversation) then raise exception 'Participant access required';end if;
 if p_envelope is null or length(p_envelope) not between 100 and 200000 then raise exception 'Invalid encrypted envelope';end if;
 outer_json=p_envelope::jsonb;payload=(outer_json->>'payload')::jsonb;
 if payload->>'v' is distinct from '1' or payload->>'conversation' is distinct from p_conversation::text
  or payload->>'purpose' is distinct from p_purpose or payload->>'sender' is distinct from auth.uid()::text
  or length(coalesce(outer_json->>'signature','')) not between 40 and 1024
  or jsonb_typeof(payload->'packets') is distinct from 'object' then raise exception 'Invalid encrypted envelope';end if;
 nonce=(payload->>'nonce')::uuid;
 if nonce is null or not exists(select 1 from chat_devices where user_id=auth.uid() and device_id=payload->>'device' and active) then raise exception 'Active sender device required';end if;
 if (select count(distinct d.user_id) from chat_devices d join conversations c on d.user_id in(c.customer_id,c.owner_id) where c.id=p_conversation and d.active)<>2 then raise exception 'Both participants need encrypted devices';end if;
 select count(*) into expected from chat_devices d join conversations c on d.user_id in(c.customer_id,c.owner_id) where c.id=p_conversation and d.active;
 if (select count(*) from jsonb_object_keys(payload->'packets'))<>expected or exists(
  select 1 from chat_devices d join conversations c on d.user_id in(c.customer_id,c.owner_id)
  where c.id=p_conversation and d.active and length(coalesce(payload->'packets'->>d.device_id,'')) not between 40 and 40000
 ) then raise exception 'Device list changed. Verify devices and retry';end if;
 return nonce;
end $$;

create function public.send_encrypted_message(p_conversation bigint,p_envelope text) returns void
language plpgsql security definer set search_path=public,pg_temp as $$
declare nonce uuid;
begin
 perform 1 from conversations where id=p_conversation for update;
 nonce=validate_chat_envelope(p_conversation,'message',p_envelope);
 if not exists(select 1 from messages where conversation_id=p_conversation and sender_id=auth.uid() and encrypted_nonce=nonce)
 and (select count(*) from messages where sender_id=auth.uid() and created_at>now()-interval '1 minute')>=30 then raise exception 'Please wait before sending more messages';end if;
 insert into messages(conversation_id,sender,sender_id,text,encrypted_nonce)
 values(p_conversation,auth.uid()::text,auth.uid(),'e2ee:v1:'||p_envelope,nonce)
 on conflict(conversation_id,sender_id,encrypted_nonce) where encrypted_nonce is not null do nothing;
 update conversations set last_message='Encrypted message',last_message_at=now() where id=p_conversation;
end $$;
create or replace function public.send_conversation_message(p_conversation bigint,p_text text) returns void
language plpgsql security definer set search_path=public,pg_temp as $$
begin raise exception 'Update the app: new messages require end-to-end encryption';end $$;
-- Old direct INSERT policies must not bypass encryption.
revoke insert,update on public.messages from authenticated;

create table public.voice_calls (
 id uuid primary key,
 conversation_id bigint not null references public.conversations(id),
 caller_id uuid not null references auth.users(id),
 callee_id uuid not null references auth.users(id),
 key_envelope text not null,
 status text not null default 'RINGING' check(status in('RINGING','ACCEPTED','DECLINED','ENDED')),
 created_at timestamptz not null default now(),
 expires_at timestamptz not null default now()+interval '60 seconds',
 ended_at timestamptz
);
alter table public.voice_calls enable row level security;
revoke all on public.voice_calls from anon,authenticated;
grant select on public.voice_calls to authenticated;
create policy voice_calls_participant on public.voice_calls for select to authenticated using(auth.uid() in(caller_id,callee_id));

create or replace function public.revoke_chat_device(p_device text) returns void
language plpgsql security definer set search_path=public,pg_temp as $$
begin
 update chat_devices set active=false where user_id=auth.uid() and device_id=p_device and active;
 if found then
  update voice_calls set status='ENDED',ended_at=now(),expires_at=now()
  where auth.uid() in(caller_id,callee_id) and status in('RINGING','ACCEPTED');
 end if;
end $$;

create function public.start_voice_call(p_id uuid,p_conversation bigint,p_envelope text) returns jsonb
language plpgsql security definer set search_path=public,pg_temp as $$
declare peer uuid; row voice_calls;
begin
 perform 1 from conversations where id=p_conversation for update;
 perform validate_chat_envelope(p_conversation,'call:'||p_id::text,p_envelope);
 select case when customer_id=auth.uid() then owner_id else customer_id end into peer from conversations where id=p_conversation;
 -- Lock both users in stable order to prevent cross-conversation call races.
 perform pg_advisory_xact_lock(hashtext(least(auth.uid()::text,peer::text)));
 perform pg_advisory_xact_lock(hashtext(greatest(auth.uid()::text,peer::text)));
 if exists(select 1 from voice_calls where status in('RINGING','ACCEPTED') and expires_at>now() and (caller_id in(auth.uid(),peer) or callee_id in(auth.uid(),peer))) then raise exception 'One participant is already in a call';end if;
 if (select count(*) from voice_calls where caller_id=auth.uid() and created_at>now()-interval '1 minute')>=3 then raise exception 'Please wait before calling again';end if;
 insert into voice_calls(id,conversation_id,caller_id,callee_id,key_envelope) values(p_id,p_conversation,auth.uid(),peer,p_envelope) returning * into row;
 return to_jsonb(row);
end $$;
create function public.answer_voice_call(p_id uuid,p_accept boolean) returns jsonb
language plpgsql security definer set search_path=public,pg_temp as $$
declare row voice_calls;
begin
 update voice_calls set status=case when p_accept then 'ACCEPTED' else 'DECLINED' end,
 expires_at=case when p_accept then now()+interval '30 minutes' else now() end
 where id=p_id and callee_id=auth.uid() and status='RINGING' and expires_at>now() returning * into row;
 if row.id is null then raise exception 'Call expired or cannot be answered';end if;
 return to_jsonb(row);
end $$;
create function public.end_voice_call(p_id uuid) returns void language sql security definer set search_path=public,pg_temp as $$
 update voice_calls set status='ENDED',ended_at=now(),expires_at=now() where id=p_id and auth.uid() in(caller_id,callee_id) and status in('RINGING','ACCEPTED');
$$;
create function public.my_voice_calls() returns setof public.voice_calls language sql stable security definer set search_path=public,pg_temp as $$
 select * from voice_calls where auth.uid() in(caller_id,callee_id) and created_at>now()-interval '1 day' order by created_at desc limit 30;
$$;

revoke all on function register_chat_device(text,text),revoke_chat_device(text),conversation_devices(bigint),validate_chat_envelope(bigint,text,text),send_encrypted_message(bigint,text),start_voice_call(uuid,bigint,text),answer_voice_call(uuid,boolean),end_voice_call(uuid),my_voice_calls() from public,anon,authenticated;
grant execute on function register_chat_device(text,text),revoke_chat_device(text),conversation_devices(bigint),send_encrypted_message(bigint,text),start_voice_call(uuid,bigint,text),answer_voice_call(uuid,boolean),end_voice_call(uuid),my_voice_calls() to authenticated;
