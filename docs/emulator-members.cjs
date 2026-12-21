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
 const apt='M'+Date.now();
 const admin=(await user('admin'+apt,'ADMIN',null)).idToken;
 const first=await user('first'+apt,'RESIDENT',apt);
 const next=await user('next'+apt,'RESIDENT',apt);
 const outsider=await user('other'+apt,'RESIDENT','OTHER');
 const h='/households/'+apt, m=h+'/members/', r=first.idToken;
 const setHead=(who,id,status=200)=>http(db+h,'PATCH',who,{fields:fields({head:id,active:[]})},status);
 await http(db+'/apartments/'+apt,'PATCH','owner',{fields:{code:value(apt),active:value(true),maxResidents:{integerValue:'2'}}});
 await setHead(r,first.localId,403);
 await setHead(admin,outsider.localId,403);
 await setHead(admin,first.localId);
 await http(db+m+'a','GET',next.idToken,undefined,403);
 const person={name:'Test',relation:'TENANT',phone:'',birth:new Date('1998-02-10'),start:new Date('2020-01-01'),end:null,leaving:false};
 const pending={draft:person,current:null,state:'PENDING',reason:''};
 function write(path,data,time=true){
   const w={update:{name:db.split('/v1/')[1]+path,fields:fields(data)}};
   if(time) w.updateTransforms=[{fieldPath:'updatedAt',setToServerValue:'REQUEST_TIME'}];
   return w;
 }
 const commit=(token,writes,want=200)=>http(db+':commit','POST',token,{writes},want);
 const slots=ids=>write(h,{head:first.localId,active:ids},false);
 const approve=id=>write(m+id,{...pending,state:'APPROVED',current:person});
 await commit(r,[write(m+'a',{...pending,draft:{...person,phone:'*123#'}})],403);
 await commit(r,[write(m+'a',pending),write(m+'b',pending)]);
 await commit(r,[approve('a')],403);
 await commit(admin,[approve('a'),slots(['a'])]);
 await commit(admin,[approve('b'),slots(['a','b'])],403);
 await commit(admin,[write(m+'b',{...pending,state:'REJECTED',reason:'Full'})]);
 const changed={...pending,current:person,draft:{...person,name:'New'}};
 await commit(r,[write(m+'a',changed)]);
 await commit(admin,[write(m+'a',{...changed,state:'REJECTED',reason:'Check'})]);
 const leaving={...changed,draft:{...person,end:new Date('2021-01-01'),leaving:true}};
 await commit(r,[write(m+'a',{...leaving,draft:{...leaving.draft,name:'Different'}})],403);
 await commit(r,[write(m+'a',leaving)]);
 await commit(admin,[write(m+'a',{...leaving,state:'LEFT',current:leaving.draft}),slots([])]);
 await commit(r,[write(m+'a',pending)],403);
 await setHead(admin,next.localId);
 await http(db+m+'a','GET',r,undefined,403);
 await http(db+m+'a','GET',next.idToken);
 console.log('PASS owner transfer, scope, validation, approval, capacity, rejection, revision, move-out and history');
}
main().catch(e=>{console.error(e);process.exitCode=1});
