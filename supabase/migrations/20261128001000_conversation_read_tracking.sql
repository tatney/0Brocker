-- Per-participant read cursors. Existing messages start unread for their recipient.
-- No client may write cursors directly or mark another participant's messages read.
create table public.conversation_reads (
 conversation_id bigint not null references public.conversations(id) on delete cascade,
 user_id uuid not null references auth.users(id) on delete cascade,
 last_read_message_id bigint not null default 0 check(last_read_message_id>=0),
 primary key(conversation_id,user_id)
);
alter table public.conversation_reads enable row level security;
revoke all on public.conversation_reads from anon,authenticated;
grant select on public.conversation_reads to authenticated;
create policy conversation_reads_own on public.conversation_reads for select to authenticated
 using(user_id=auth.uid() and public.conversation_participant(conversation_id));
create or replace function public.my_conversations() returns setof jsonb
language sql stable security definer set search_path=public,pg_temp as $$
 select to_jsonb(c)||jsonb_build_object('unread_count',(
  select count(*) from public.messages m
  where m.conversation_id=c.id and m.sender_id is distinct from auth.uid()
    and m.id>coalesce(r.last_read_message_id,0)
 )) from public.conversations c
 left join public.conversation_reads r on r.conversation_id=c.id and r.user_id=auth.uid()
 where auth.uid() is not null and auth.uid() in(c.customer_id,c.owner_id)
 order by c.last_message_at desc,c.id desc;
$$;
create or replace function public.mark_conversation_read(p_conversation bigint,p_through_message bigint)
returns void language plpgsql security definer set search_path=public,pg_temp as $$
declare seen bigint;
begin
 if auth.uid() is null or not public.conversation_participant(p_conversation) then raise exception 'Participant access required'; end if;
 if p_through_message is null or p_through_message<0 then raise exception 'Valid read cursor required'; end if;
 select coalesce(max(id),0) into seen from public.messages where conversation_id=p_conversation and id<=p_through_message;
 insert into public.conversation_reads(conversation_id,user_id,last_read_message_id)
 values(p_conversation,auth.uid(),seen)
 on conflict(conversation_id,user_id) do update set last_read_message_id=greatest(conversation_reads.last_read_message_id,excluded.last_read_message_id);
end $$;
revoke all on function public.my_conversations(),public.mark_conversation_read(bigint,bigint) from public;
grant execute on function public.my_conversations(),public.mark_conversation_read(bigint,bigint) to authenticated;
create index messages_unread_cursor_idx on public.messages(conversation_id,id);
