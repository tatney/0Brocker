import { handleAccountProfile } from './handler.ts';
Deno.serve(req=>handleAccountProfile(req));
