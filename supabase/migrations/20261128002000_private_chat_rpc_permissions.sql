-- Supabase projects may grant new functions directly to anon through default
-- privileges. Remove that direct grant as well as PUBLIC for private chat RPCs.
revoke all on function public.my_conversations(),public.mark_conversation_read(bigint,bigint) from anon;
