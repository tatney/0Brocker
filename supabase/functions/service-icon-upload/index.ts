import {handleServiceIconUpload} from './handler.ts';
Deno.serve(req=>handleServiceIconUpload(req));
