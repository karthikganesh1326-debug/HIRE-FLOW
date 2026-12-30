// Safe, one-way migration. Default mode is dry-run; pass --apply to write to MySQL.
const { MongoClient, ObjectId } = require('mongodb');
const mysql = require('mysql2/promise');

const mappings = [
  { collection: 'users', table: 'users', fields: ['id','name','email','password','avatar','created_at','version_key'], map: d => ({id:id(d._id),name:d.name,email:d.email,password:d.password,avatar:d.avatar ?? '',created_at:date(d.createdAt),version_key:d.__v ?? 0}) },
  { collection: 'candidates', table: 'candidates', fields: ['id','user_id','name','email','phone','location','avatar','status','rating','applied_date','experience','skills','department','created_at','updated_at','version_key'], map: d => ({id:id(d._id),user_id:id(d.userId),name:d.name,email:d.email,phone:d.phone,location:d.location,avatar:d.avatar,status:d.status,rating:d.rating,applied_date:d.appliedDate,experience:d.experience,skills:JSON.stringify(d.skills ?? []),department:d.department,created_at:date(d.createdAt),updated_at:date(d.updatedAt),version_key:d.__v ?? 0}) },
  { collection: 'interviews', table: 'interviews', fields: ['id','candidate_id','interviewer','position','department','interview_date','interview_time','duration','stage','user_id','created_at','updated_at','version_key'], map: d => ({id:id(d._id),candidate_id:id(d.candidateId),interviewer:d.interviewer,position:d.position,department:d.department,interview_date:d.date,interview_time:d.time,duration:d.duration,stage:d.stage,user_id:id(d.userId),created_at:date(d.createdAt),updated_at:date(d.updatedAt),version_key:d.__v ?? 0}) },
  { collection: 'assignedinterviewers', table: 'assigned_interviewers', fields: ['id','name','avatar','user_id','created_at','version_key'], map: d => ({id:id(d._id),name:d.name,avatar:d.avatar,user_id:id(d.userId),created_at:date(d.createdAt),version_key:d.__v ?? 0}) },
  { collection: 'sections', table: 'sections', fields: ['id','name','details','duration','question_count','section_order','is_active','user_id','created_at','updated_at','version_key'], map: d => ({id:id(d._id),name:d.name,details:d.details ?? '',duration:d.duration ?? 0,question_count:d.questionCount ?? 0,section_order:d.order ?? 0,is_active:d.isActive ?? true,user_id:id(d.userId),created_at:date(d.createdAt),updated_at:date(d.updatedAt),version_key:d.__v ?? 0}) },
  { collection: 'interviewquestions', table: 'interview_questions', fields: ['id','interview_id','prompt','competency','question_time','level','question_order','created_at','updated_at','version_key'], map: d => ({id:id(d._id),interview_id:id(d.interviewId),prompt:d.prompt,competency:d.competency,question_time:d.time,level:d.level,question_order:d.order ?? 0,created_at:date(d.createdAt),updated_at:date(d.updatedAt),version_key:d.__v ?? 0}) },
  { collection: 'notifications', table: 'notifications', fields: ['id','title','message','type','is_read','user_id','related_id','icon','priority','created_at','updated_at','version_key'], map: d => ({id:id(d._id),title:d.title,message:d.message,type:d.type ?? 'general',is_read:d.read ?? false,user_id:d.userId == null ? null : id(d.userId),related_id:d.relatedId == null ? null : id(d.relatedId),icon:d.icon,priority:d.priority ?? 'medium',created_at:date(d.createdAt),updated_at:date(d.updatedAt),version_key:d.__v ?? 0}) }
];
const id = value => value == null ? null : value instanceof ObjectId ? value.toHexString() : String(value);
const date = value => value ? new Date(value) : new Date();
const required = name => { if (!process.env[name]) throw new Error(`Missing environment variable ${name}`); return process.env[name]; };
const eq = (a,b) => JSON.stringify(a) === JSON.stringify(b);
function compare(m,row,actual,sourceDoc){
  for(const field of m.fields){
    if(row[field]===undefined)continue;
    let got=actual[field],want=row[field];
    if(field==='skills'){try{got=typeof got==='string'?JSON.stringify(JSON.parse(got)):JSON.stringify(got);want=JSON.stringify(JSON.parse(want));}catch{throw new Error(`${m.collection}/${row.id} has invalid skills JSON in the target`);}}
    else if(['is_active','is_read'].includes(field))got=Boolean(got);
    else if(['created_at','updated_at'].includes(field)){
      const sourceKey=field==='created_at'?'createdAt':'updatedAt';if(!sourceDoc[sourceKey])continue;
      const gotMs=new Date(got).getTime(),wantMs=new Date(want).getTime();if(!Number.isFinite(gotMs)||!Number.isFinite(wantMs)||Math.abs(gotMs-wantMs)>1000)throw new Error(`${m.collection}/${row.id} timestamp ${field} differs in ${m.table}`);continue;
    }
    if(!eq(got,want))throw new Error(`${m.collection}/${row.id} has different ${field} in ${m.table}`);
  }
}

async function main() {
  const apply = process.argv.includes('--apply');
  if (process.argv.includes('--dry-run') && apply) throw new Error('Choose either --dry-run or --apply');
  const mongo = new MongoClient(required('MONGO_URI'));
  const sql = await mysql.createConnection({host:required('MYSQL_HOST'),port:Number(process.env.MYSQL_PORT||3306),user:required('MYSQL_USER'),password:required('MYSQL_PASSWORD'),database:required('MYSQL_DATABASE'),timezone:'Z'});
  let tx = false;
  try {
    await mongo.connect();
    const db=mongo.db(process.env.MONGO_DATABASE || undefined);
    const source=new Map();
    for (const m of mappings) source.set(m.collection,await db.collection(m.collection).find({}).toArray());

    const userIds=new Set(source.get('users').map(d=>id(d._id)));
    const candidateIds=new Set(source.get('candidates').map(d=>id(d._id)));
    const interviewIds=new Set(source.get('interviews').map(d=>id(d._id)));
    const missing=[];
    const ref=(collection,doc,field,set,label)=>{if(doc[field]!=null&&!set.has(id(doc[field])))missing.push({collection,id:id(doc._id),field,missingId:id(doc[field]),expected:label});};
    for(const d of source.get('candidates')) ref('candidates',d,'userId',userIds,'users');
    for(const d of source.get('interviews')) {ref('interviews',d,'userId',userIds,'users');ref('interviews',d,'candidateId',candidateIds,'candidates');}
    for(const d of source.get('assignedinterviewers')) ref('assignedinterviewers',d,'userId',userIds,'users');
    for(const d of source.get('interviewquestions')) ref('interviewquestions',d,'interviewId',interviewIds,'interviews');
    for(const d of source.get('notifications')) ref('notifications',d,'userId',userIds,'users');
    const interviewerIds=new Set(source.get('assignedinterviewers').map(d=>id(d._id)));
    for(const d of source.get('notifications')){const target=d.type==='candidate'?candidateIds:d.type==='interview'?interviewIds:d.type==='interviewer'?interviewerIds:null;if(target)ref('notifications',d,'relatedId',target,`${d.type} records`);}
    if(missing.length) throw Object.assign(new Error('Source contains dangling references; no target writes were made'),{details:missing});

    if(apply){await sql.beginTransaction();tx=true;}
    const report=[];
    for(const m of mappings){
      const docs=source.get(m.collection),seen=new Set();let inserted=0,alreadyPresent=0;
      for(const doc of docs){
        const row=m.map(doc);if(!row.id)throw new Error(`${m.collection} document has no _id`);if(seen.has(row.id))throw new Error(`${m.collection} contains duplicate id ${row.id}`);seen.add(row.id);
        const selectFields=m.fields.map(f=>'`'+f+'`').join(',');
        const [existing]=await sql.execute('SELECT '+selectFields+' FROM `'+m.table+'` WHERE id=?',[row.id]);
        if(existing.length){
          try{compare(m,row,existing[0],doc);}catch(e){throw new Error(`${e.message}; no rows from this run committed`);}
          alreadyPresent++;continue;
        }
        if(apply){const fields=m.fields.filter(f=>row[f]!==undefined);const colNames=fields.map(f=>'`'+f+'`').join(',');await sql.execute('INSERT INTO `'+m.table+'` ('+colNames+') VALUES ('+fields.map(()=>'?').join(',')+')',fields.map(f=>row[f]));const [[created]]=await sql.execute('SELECT '+selectFields+' FROM `'+m.table+'` WHERE id=?',[row.id]);compare(m,row,created,doc);inserted++;}
      }
      let matching=0;
      for(const sourceDoc of docs){const [[r]]=await sql.execute('SELECT COUNT(*) AS n FROM `'+m.table+'` WHERE id=?',[id(sourceDoc._id)]);matching+=Number(r.n);}
      if(apply&&matching!==docs.length)throw new Error(`${m.collection}: expected ${docs.length} matching target IDs but found ${matching}`);
      report.push({collection:m.collection,table:m.table,source:docs.length,inserted,alreadyPresent,matchingTargetIds:matching,verified:matching===docs.length});
    }
    if(apply){await sql.commit();tx=false;}
    console.log(JSON.stringify({mode:apply?'apply':'dry-run',writes:apply?'committed':'none',collections:report},null,2));
  } catch(error) {
    if(tx) await sql.rollback();
    if(error.details)console.error(JSON.stringify({error:error.message,missingReferences:error.details},null,2));
    else console.error('Migration stopped:',error.message);
    process.exitCode=1;
  } finally {await sql.end();await mongo.close();}
}
main().catch(error=>{console.error('Migration could not start:',error.message);process.exitCode=1;});
