import { useEffect, useState } from 'react';
import { RefreshCw, ParkingSquare } from 'lucide-react';
import { api, ApiClientError } from '../api/client';
import { iteration } from '../iteration';
import { ParkingMap } from '../components/ParkingMap';
import { StatusMessage } from '../components/StatusMessage';
import type { ParkingLot, ParkingLayout, ParkingSpotAvailability, Vehicle } from '../types';
import { defaultPeriod } from '../utils/date';

export function IterationParkingPage({token,onUnauthorized}:{token:string;onUnauthorized:()=>void}) {
  const [lots,setLots]=useState<ParkingLot[]>([]);
  const [layout,setLayout]=useState<ParkingLayout>();
  const [levelId,setLevelId]=useState('');
  const [spotId,setSpotId]=useState('');
  const [vehicles,setVehicles]=useState<Vehicle[]>([]);
  const [message,setMessage]=useState<string>();
  const [loading,setLoading]=useState(false);
  const [period,setPeriod]=useState(defaultPeriod);
  const level=layout?.levels.find(l=>l.id===levelId);
  const spots:ParkingSpotAvailability[]=(level?.spots??[]).map(s=>({...s,availabilityStatus:s.active?'AVAILABLE':'INACTIVE'}));
  const spot=spots.find(s=>s.id===spotId);
  function fail(e:unknown) {if(e instanceof ApiClientError && e.status===401) onUnauthorized();else setMessage(e instanceof Error?e.message:'Не удалось загрузить парковку');}
  async function loadLayout(id:string) {
    setLoading(true);setMessage(undefined);setSpotId('');
    try {const next=await (iteration===2?api.adminParkingLotLayout(token,id):api.parkingLotLayout(token,id));setLayout(next);setLevelId(next.levels[0]?.id??'');}
    catch(e){setLayout(undefined);fail(e);}finally{setLoading(false);}
  }
  async function load() {
    setLoading(true);setMessage(undefined);
    try {
      const [next,cars]=await Promise.all([iteration===2?api.adminParkingLots(token):api.availableParkingLots(token),iteration===2?Promise.resolve([]):api.vehicles(token)]);
      setLots(next);setVehicles(cars);
      const selected=next.find(l=>l.id===layout?.parkingLotId)??next.find(l=>l.defaultLot)??next[0];
      if(selected) await loadLayout(selected.id); else {setLayout(undefined);setLevelId('');setSpotId('');}
    }catch(e){fail(e);}finally{setLoading(false);}
  }
  useEffect(()=>{void load();},[token]);
  return <section className="page-stack">
    <header className="page-header"><div><h1>{layout?.parkingLotName??'Парковка'}</h1><p>{layout?.address??'Доступ к парковкам выдает администратор'}</p></div><button className="secondary-button" onClick={()=>void load()} disabled={loading}><RefreshCw size={16}/>Обновить</button></header>
    <StatusMessage message={message} tone="error"/>
    <section className="toolbar-panel">
      <label><span>Парковка</span><select value={layout?.parkingLotId??''} disabled={loading||!lots.length} onChange={e=>void loadLayout(e.target.value)}><option value="">Не выбрана</option>{lots.map(l=><option key={l.id} value={l.id}>{l.code} · {l.name}</option>)}</select></label>
      <label><span>Автомобиль{iteration===2?' (макет)':''}</span><select defaultValue=""><option value="">Не выбран</option>{iteration===2?<option>А123ВС36 · пример</option>:vehicles.filter(v=>v.active).map(v=><option key={v.id} value={v.id}>{v.licensePlate}</option>)}</select></label>
      <label><span>Начало</span><input type="datetime-local" value={period.startsAt} onChange={e=>setPeriod({...period,startsAt:e.target.value})}/></label>
      <label><span>Окончание</span><input type="datetime-local" value={period.endsAt} onChange={e=>setPeriod({...period,endsAt:e.target.value})}/></label>
    </section>
    <StatusMessage tone="info" message="Предварительная схема. Выбор автомобиля и времени — макет; занятость мест пока не рассчитывается."/>
    {layout && <div className="level-tabs" role="tablist" aria-label="Уровни парковки">{layout.levels.map(l=><button key={l.id} className={l.id===levelId?'level-tab level-tab--active':'level-tab'} disabled={!l.active} onClick={()=>{setLevelId(l.id);setSpotId('');}}>{l.name}</button>)}</div>}
    <div className="parking-layout-grid"><section className="parking-map-panel">{level?<ParkingMap level={level} spots={spots} elements={level.elements??[]} selectedSpotId={spotId} canSelectSpot={()=>true} onSpotSelect={s=>setSpotId(s.id)}/>:<div className="empty-state">{loading?'Загрузка схемы…':'Нет доступных парковок'}</div>}</section>
    <aside className="panel"><div className="panel-title"><ParkingSquare size={18}/><h2>Выбранное место</h2></div>{spot?<div className="spot-summary"><strong>{spot.code}</strong><span>{spot.active?'Доступно в схеме':'Отключено'}</span><small>{spot.widthMeters} × {spot.lengthMeters} м</small><p>Бронирование появится на следующем этапе.</p></div>:<div className="empty-state">Выберите место на схеме</div>}</aside></div>
  </section>;
}
