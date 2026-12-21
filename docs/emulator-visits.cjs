const db='http://127.0.0.1:8080/v1/projects/demo-amenity-walkin/databases/(default)/documents';
const auth='http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signUp?key=fake';
const value=v=>typeof v==='object'&&v!==null&&!(v instanceof Date)&&!Array.isArray(v)?{mapValue:{fields:fields(v)}}:typeof v==='boolean'?{booleanValue:v}:v===null?{nullValue:null}:v instanceof Date?{timestampValue:v.toISOString()}:Array.isArray(v)?{arrayValue:{values:v.map(value)}}:{stringValue:v};
const fields=o=>Object.fromEntries(Object.entries(o).map(([k,v])=>[k,value(v)]));
async function http(url,method,token,body,want=200){
 const r=await fetch(url,{method,headers:{'Content-Type':'application/json',...(token?{Authorization:'Bearer '+token}:{})},body:body===undefined?undefined:JSON.stringify(body)});
 const d=await r.json();
 if(r.status!==want)throw Error(method+' '+r.status+' '+JSON.stringify(d).slice(0,250)); return d;
}
async function user(alias,role,apartmentId){
 const u=await http(auth,'POST',null,{email:alias+'@example.test',password:'LocalEmulatorOnly123',returnSecureToken:true});
 await http(db+'/users/'+u.localId,'PATCH','owner',{fields:fields({role,apartmentId,status:'ACTIVE'})});
 return u;
}
// Local demo Auth and Firestore emulators only. Each run uses an isolated apartment.
async function main(){
 const apt='V'+Date.now();
 const admin=(await user('admin'+apt,'ADMIN',null)).idToken;
 const owner=await user('resident'+apt,'RESIDENT',apt);
 const other=(await user('other'+apt,'RESIDENT',apt)).idToken;
 const r=owner.idToken;
 const now=Date.now();
 const pass={name:'Test',phone:'0901234567',createdBy:owner.localId,apartmentId:apt,
   arrival:new Date(now-60000),expires:new Date(now+3600000),state:'READY'};
 const id=()=>require('node:crypto').randomBytes(8).toString('hex').toUpperCase();
 const a=id(),b=id(),c=id(),d=id();
 const path=k=>'/visits/'+k;
 function save(token,k,data,stamp,status=200){
   const write={update:{name:db.split('/v1/')[1]+path(k),fields:fields(data)},
    updateTransforms:[{fieldPath:stamp,setToServerValue:'REQUEST_TIME'}]};
   if(stamp!=='createdAt')write.updateMask={fieldPaths:Object.keys(data)};
   return http(db+':commit','POST',token,{writes:[write]},status);
 }
 const enter=(k,status=200)=>save(admin,k,{state:'INSIDE'},'enteredAt',status);
 const exit=(k,status=200)=>save(admin,k,{state:'LEFT'},'exitedAt',status);
 await save(r,a,{...pass,apartmentId:'OTHER'},'createdAt',403);
 await save(r,a,pass,'createdAt');
 await http(db+path(a),'GET',other,undefined,403);
 await http(db+path(a),'GET',null,undefined,403);
 await save(r,a,{state:'INSIDE'},'enteredAt',403);
 await exit(a,403);
 await save(admin,a,{state:'INSIDE',name:'tamper'},'enteredAt',403);
 await enter(a);
 await enter(a,403);
 await save(r,a,{state:'CANCELLED'},'cancelledAt',403);
 await exit(a);
 await enter(a,403);
 await exit(a,403);
 await save(r,b,pass,'createdAt');
 await save(r,b,{state:'CANCELLED'},'cancelledAt');
 await enter(b,403);
 await save(r,c,{...pass,arrival:new Date(now+600000)},'createdAt');
 await enter(c,403);
 await save(r,d,{...pass,expires:new Date(now-500)},'createdAt',403);
 await http(db+path(d),'PATCH','owner',{fields:fields({...pass,expires:new Date(now-500),createdAt:new Date(now-60000)})});
 await enter(d,403);
 console.log('PASS private passes, timed entry, exit, cancellation, no replay or tampering');
}
main().catch(e=>{console.error(e);process.exitCode=1});
