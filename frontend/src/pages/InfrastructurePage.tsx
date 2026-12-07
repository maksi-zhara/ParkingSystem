import { useEffect, useState, type FormEvent } from 'react';
import { Plus, Save, RefreshCw, Settings2 } from 'lucide-react';
import { api, ApiClientError } from '../api/client';
import { StatusMessage } from '../components/StatusMessage';
import { ParkingMap } from '../components/ParkingMap';
import type { ParkingLot, ParkingLayout } from '../types';
import { createEmptyLotForm,createEmptyLevelForm,createEmptySpotForm,createLotForm,createLevelForm,createSpotForm,toParkingLotRequest,toParkingLevelRequest,toParkingSpotRequest,validateLotForm,validateLevelForm,validateSpotForm } from '../utils/adminParking';

const labels:Record<string,string>={code:'Код',name:'Название',address:'Адрес',defaultLot:'Основная парковка',active:'Активно',levelType:'Тип уровня',sortOrder:'Порядок',schemeWidth:'Ширина схемы',schemeHeight:'Высота схемы',backgroundImageUrl:'Фон схемы (URL)',zoneCode:'Зона',spotType:'Тип места',placementType:'Расположение',widthMeters:'Ширина, м',lengthMeters:'Длина, м',x:'X на схеме',y:'Y на схеме',displayWidth:'Ширина на схеме',displayHeight:'Высота на схеме',rotationDeg:'Поворот, °'};
const options:Record<string,[string,string][]>= {levelType:[['SURFACE','Наземный'],['UNDERGROUND','Подземный'],['MULTI_LEVEL','Многоуровневый']],spotType:[['STANDARD','Стандартное'],['LARGE','Большое'],['BUS','Автобус'],['SERVICE','Служебное']],placementType:[['PERPENDICULAR','Перпендикулярно'],['PARALLEL','Параллельно'],['BUS','Автобус'],['SERVICE','Служебное']]};

export function InfrastructurePage({token,onUnauthorized}:{token:string;onUnauthorized:()=>void}) {
  const [lots,setLots]=useState<ParkingLot[]>([]);
  const [layout,setLayout]=useState<ParkingLayout>();
  const [levelId,setLevelId]=useState('');
  const [kind,setKind]=useState<'lot'|'level'|'spot'>('lot');
  const [editId,setEditId]=useState('');
  const [lotForm,setLotForm]=useState(createEmptyLotForm);
  const [levelForm,setLevelForm]=useState(()=>createEmptyLevelForm());
  const [spotForm,setSpotForm]=useState(()=>createEmptySpotForm());
  const [message,setMessage]=useState<string>();
  const [tone,setTone]=useState<'error'|'success'>('error');
  const [loading,setLoading]=useState(false);
  const level=layout?.levels.find(l=>l.id===levelId);
  const form=kind==='lot'?lotForm:kind==='level'?levelForm:spotForm;
  function fail(e:unknown){setTone('error');if(e instanceof ApiClientError&&e.status===401)onUnauthorized();else setMessage(e instanceof Error?e.message:'Не удалось сохранить');}
  async function load(id?:string) {
    setLoading(true);
    try {const list=await api.adminParkingLots(token);setLots(list);const next=list.find(l=>l.id===id)??list[0];if(next){const data=await api.adminParkingLotLayout(token,next.id);setLayout(data);setLevelId(old=>data.levels.some(l=>l.id===old)?old:data.levels[0]?.id??'');}else setLayout(undefined);}
    catch(e){fail(e);}finally{setLoading(false);}
  }
  useEffect(()=>{void load();},[token]);
  function start(next:typeof kind,id='') {
    setKind(next);setEditId(id);setMessage(undefined);
    if(next==='lot'){const obj=lots.find(l=>l.id===id);setLotForm(obj?createLotForm(obj):createEmptyLotForm());}
    if(next==='level'){const obj=layout?.levels.find(l=>l.id===id);setLevelForm(obj?createLevelForm(obj):createEmptyLevelForm());}
    if(next==='spot'){const obj=level?.spots.find(s=>s.id===id);setSpotForm(obj?createSpotForm(obj):createEmptySpotForm(level));}
  }
  async function save(e:FormEvent){
    e.preventDefault();setMessage(undefined);
    const error=kind==='lot'?validateLotForm(lotForm):kind==='level'?validateLevelForm(levelForm):validateSpotForm(spotForm);
    if(error.length){setTone('error');setMessage(error.join('. '));return;}
    setLoading(true);
    try {
      let nextLot=layout?.parkingLotId;
      if(kind==='lot'){const payload=toParkingLotRequest(lotForm);const saved=await(editId?api.updateParkingLot(token,editId,payload):api.createParkingLot(token,payload));nextLot=saved.id;setEditId(saved.id);}
      else if(kind==='level'&&layout){const payload=toParkingLevelRequest(levelForm);const saved=await(editId?api.updateParkingLevel(token,editId,payload):api.createParkingLevel(token,layout.parkingLotId,payload));setEditId(saved.id);setLevelId(saved.id);}
      else if(kind==='spot'&&level){const payload=toParkingSpotRequest(spotForm);const saved=await(editId?api.updateParkingSpot(token,editId,payload):api.createParkingSpot(token,level.id,payload));setEditId(saved.id);}
      else throw new Error('Сначала выберите парковку и уровень');
      await load(nextLot);setTone('success');setMessage('Изменения сохранены');
    }catch(e){fail(e);}finally{setLoading(false);}
  }
  function update(key:string,value:string|number|boolean){if(kind==='lot')setLotForm({...lotForm,[key]:value});else if(kind==='level')setLevelForm({...levelForm,[key]:value});else setSpotForm({...spotForm,[key]:value});}
  return <section className="page-stack"><header className="page-header"><div><h1>Парковки</h1><p>Парковки, уровни и парковочные места</p></div><button className="secondary-button" disabled={loading} onClick={()=>void load(layout?.parkingLotId)}><RefreshCw size={16}/>Обновить</button></header>
    <StatusMessage message={message} tone={tone}/>
    <section className="toolbar-panel"><label><span>Парковка</span><select value={layout?.parkingLotId??''} disabled={loading} onChange={e=>{setEditId('');void load(e.target.value);}}><option value="" disabled>Не выбрана</option>{lots.map(l=><option key={l.id} value={l.id}>{l.name}</option>)}</select></label><button className="secondary-button" onClick={()=>start('lot')}><Plus size={16}/>Добавить парковку</button><button className="secondary-button" disabled={!layout} onClick={()=>start('lot',layout?.parkingLotId)}>Изменить парковку</button></section>
    <div className="level-tabs">{layout?.levels.map(l=><button key={l.id} className={l.id===levelId?'level-tab level-tab--active':'level-tab'} onClick={()=>{setLevelId(l.id);setEditId('');}}>{l.name}</button>)}<button className="secondary-button" disabled={!layout} onClick={()=>start('level')}>Добавить уровень</button><button className="secondary-button" disabled={!level} onClick={()=>start('level',levelId)}>Изменить уровень</button></div>
    <div className="parking-layout-grid"><section className="parking-map-panel">{level?<ParkingMap level={level} spots={level.spots.map(s=>({...s,availabilityStatus:s.active?'AVAILABLE':'INACTIVE'}))} elements={level.elements??[]} selectedSpotId={kind==='spot'?editId:''} canSelectSpot={()=>true} onSpotSelect={s=>start('spot',s.id)}/>:<div className="empty-state">Создайте парковку и уровень</div>}</section>
    <aside className="panel"><div className="panel-title"><Settings2 size={18}/><h2>{editId?'Изменить':'Добавить'} {kind==='lot'?'парковку':kind==='level'?'уровень':'место'}</h2></div><form className="form-grid" onSubmit={e=>void save(e)}>{Object.entries(form).map(([key,value])=><label key={key}><span>{labels[key]}</span>{options[key]?<select value={String(value)} onChange={e=>update(key,e.target.value)}>{options[key].map(([v,label])=><option value={v} key={v}>{label}</option>)}</select>:typeof value==='boolean'?<input type="checkbox" checked={value} onChange={e=>update(key,e.target.checked)}/>:<input type={typeof value==='number'?'number':'text'} step="any" value={value} onChange={e=>update(key,typeof value==='number'?Number(e.target.value):e.target.value)}/>}</label>)}<button className="primary-button" disabled={loading} type="submit"><Save size={16}/>Сохранить</button></form></aside></div>
    <section className="panel"><div className="panel-title"><h2>Места уровня</h2><button className="secondary-button" disabled={!level} onClick={()=>start('spot')}><Plus size={16}/>Добавить место</button></div><div className="data-list">{level?.spots.map(s=><article className="list-item" key={s.id}><div><h3>{s.code}</h3><span>{s.widthMeters} × {s.lengthMeters} м · {s.active?'Активно':'Отключено'}</span></div><button className="secondary-button" onClick={()=>start('spot',s.id)}>Изменить</button></article>)}</div></section>
  </section>;
}
