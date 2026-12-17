type Requester=(path:string,init:RequestInit)=>Promise<Response>;
export async function reserveEdgeBudget(request:Requester,headers:Record<string,string>,user:string,action:string) {
 const response=await request('/rest/v1/rpc/reserve_edge_budget',{method:'POST',headers:{...headers,'Content-Type':'application/json'},body:JSON.stringify({p_user:user,p_action:action})});
 if(!response.ok)throw Error('Request budget unavailable');
 const result=await response.json();
 if(typeof result.allowed!=='boolean'||!Number.isInteger(result.retry_after)||result.retry_after<1||result.retry_after>86400)throw Error('Invalid request budget');
 return result as {allowed:boolean;retry_after:number};
}
