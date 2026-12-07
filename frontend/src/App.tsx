import { useState } from 'react';
import { iteration } from './iteration';
import { Shell, type AppView } from './components/Shell';
import { AuthPage } from './pages/AuthPage';
import { VehiclesPage } from './pages/VehiclesPage';
import { ProfilePage } from './pages/ProfilePage';
import { AdminAccessPage } from './pages/AdminAccessPage';
import { IterationParkingPage } from './pages/IterationParkingPage';
import { InfrastructurePage } from './pages/InfrastructurePage';
import type { AuthSession } from './types';

export const prototypeSession: AuthSession = {accessToken:'', user:{id:'prototype',email:'teacher@example.com',fullName:'Иванов Иван',roles:['TEACHER']}};

export default function App() {
  const [session,setSession] = useState<AuthSession|null>(iteration===2?prototypeSession:null);
  const [view,setView] = useState<AppView>('parking');
  const logout=()=>{setSession(null);setView('parking');};
  if (!session) return <AuthPage onAuthenticated={s=>{setSession(s);setView('parking');}}/>;
  const isAdmin=session.user.roles.includes('PARKING_ADMIN');
  return <Shell user={session.user} view={view} onViewChange={v=>{if(v!=='reservations' && (!v.startsWith('admin')||isAdmin)) setView(v);}} onLogout={logout}
    onPrototypeRoleChange={iteration===2?admin=>{setSession({...prototypeSession,user:{...prototypeSession.user,fullName:admin?'Администратор парковки':'Иванов Иван',roles:admin?['PARKING_ADMIN']:['TEACHER']}});setView('parking');}:undefined}>
    {view==='parking' && <IterationParkingPage token={session.accessToken} onUnauthorized={logout}/>}
    {view==='vehicles' && <VehiclesPage token={session.accessToken} onUnauthorized={logout}/>}
    {view==='profile' && <ProfilePage user={session.user}/>}
    {view==='admin-parking' && isAdmin && <InfrastructurePage token={session.accessToken} onUnauthorized={logout}/>}
    {view==='admin-users' && isAdmin && <AdminAccessPage token={session.accessToken} onUnauthorized={logout}/>}
  </Shell>;
}
