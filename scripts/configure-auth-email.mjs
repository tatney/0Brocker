import {readFileSync} from 'node:fs';
const token=process.env.SUPABASE_ACCESS_TOKEN;
const project=process.env.SUPABASE_PROJECT_REF;
if(!token||!project)throw Error('Set SUPABASE_ACCESS_TOKEN and SUPABASE_PROJECT_REF');
const templates={mailer_subjects_recovery:'Reset your 0Brocker password',mailer_subjects_confirmation:'Confirm your 0Brocker email',mailer_templates_recovery:readFileSync(new URL('../supabase/templates/recovery.html',import.meta.url),'utf8'),mailer_templates_confirmation:readFileSync(new URL('../supabase/templates/confirmation.html',import.meta.url),'utf8')};
if(!process.argv.includes('--apply')) {console.log('Dry run: updates only recovery and confirmation subjects/templates. No SMTP, URLs, signup or confirmation settings change. Pass --apply to deploy.');process.exit(0)}
const response=await fetch(`https://api.supabase.com/v1/projects/${encodeURIComponent(project)}/config/auth`,{method:'PATCH',headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'},body:JSON.stringify(templates),signal:AbortSignal.timeout(20000)});
if(!response.ok) {
 const detail=(await response.text()).replaceAll(token,'[redacted]').slice(0,1500);
 throw Error('Auth template deployment failed: '+response.status+' '+detail);
}
console.log('Deployed email-code recovery and confirmation templates; no email was sent.');
