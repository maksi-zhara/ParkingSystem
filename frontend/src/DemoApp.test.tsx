import { fireEvent, render, screen, waitFor, cleanup } from '@testing-library/react';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import App from './App';
import { iteration } from './iteration';
import { api } from './api/client';
import { InfrastructurePage } from './pages/InfrastructurePage';
import { IterationParkingPage } from './pages/IterationParkingPage';
import { VehiclesPage } from './pages/VehiclesPage';
import type { ParkingLayout, ParkingLot } from './types';
const lot:ParkingLot={id:'lot1',code:'VSU_MAIN',name:'Парковка ВГУ',active:true,defaultLot:true};
const layout:ParkingLayout={parkingLotId:'lot1',parkingLotCode:'VSU_MAIN',parkingLotName:'Парковка ВГУ',levels:[{id:'level1',code:'L1',name:'Наземная',levelType:'SURFACE',sortOrder:0,schemeWidth:1000,schemeHeight:600,active:true,elements:[],spots:[{id:'spot1',code:'A01',spotType:'STANDARD',placementType:'PERPENDICULAR',widthMeters:2.5,lengthMeters:5,x:100,y:100,displayWidth:40,displayHeight:80,rotationDeg:0,active:true}]}]};
beforeEach(()=>{
  vi.spyOn(api,'adminParkingLots').mockResolvedValue([lot]);
  vi.spyOn(api,'availableParkingLots').mockResolvedValue([lot]);
  vi.spyOn(api,'adminParkingLotLayout').mockResolvedValue(layout);
  vi.spyOn(api,'parkingLotLayout').mockResolvedValue(layout);
  vi.spyOn(api,'vehicles').mockResolvedValue([]);
  vi.spyOn(api,'adminUsers').mockResolvedValue([]);
  vi.spyOn(api,'levelAvailability').mockRejectedValue(new Error('Forbidden later API'));
  vi.spyOn(api,'createReservation').mockRejectedValue(new Error('Forbidden later API'));
});
afterEach(()=>{cleanup();vi.restoreAllMocks();});
it.skipIf(iteration!==3)('edits an existing own vehicle without creating a duplicate',async()=>{
  const car={id:'car1',licensePlate:'А123ВС36',widthMeters:1.8,lengthMeters:4.5,heightMeters:1.5,active:true};
  vi.mocked(api.vehicles).mockResolvedValue([car]);
  const update=vi.spyOn(api,'updateVehicle').mockResolvedValue({...car,widthMeters:1.9});
  const create=vi.spyOn(api,'createVehicle');
  render(<VehiclesPage token="token" onUnauthorized={()=>{}}/>);
  fireEvent.click(await screen.findByTitle('Изменить автомобиль'));
  fireEvent.change(screen.getByLabelText('Ширина, м'),{target:{value:'1.9'}});
  fireEvent.click(screen.getByRole('button',{name:'Сохранить'}));
  await waitFor(()=>expect(update).toHaveBeenCalledWith('token','car1',expect.objectContaining({widthMeters:1.9})));
  expect(create).not.toHaveBeenCalled();
});
it('uses original sidebar without reservations or technical console',async()=>{
  vi.spyOn(api,'login').mockResolvedValue({accessToken:'token',tokenType:'Bearer',user:{id:'user',email:'teacher@example.com',fullName:'Иванов Иван',roles:['TEACHER']}});
  render(<App/>);
  if(iteration===3){
    fireEvent.change(screen.getByLabelText('Email'),{target:{value:'teacher@example.com'}});
    fireEvent.change(screen.getByLabelText('Пароль'),{target:{value:'password123'}});
    fireEvent.click(screen.getByRole('button',{name:'Войти'}));
  }
  await screen.findByRole('navigation',{name:'Основная навигация'});
  expect(screen.queryByRole('button',{name:'Брони'})).not.toBeInTheDocument();
  expect(screen.queryByText('API стенда')).not.toBeInTheDocument();
  await screen.findByRole('heading',{name:'Парковка ВГУ'});
  fireEvent.click(screen.getByRole('button',{name:'Автомобили'}));
  if(iteration===2){
    await screen.findByText('А123ВС36');
    expect(api.vehicles).not.toHaveBeenCalled();
    expect(screen.getByRole('button',{name:'Добавить'})).toBeDisabled();
  }else await waitFor(()=>expect(api.vehicles).toHaveBeenCalled());
});
it('shows map geometry without querying availability or booking',async()=>{
  render(<IterationParkingPage token="token" onUnauthorized={()=>{}}/>);
  fireEvent.click(await screen.findByRole('button',{name:'A01'}));
  expect(screen.getByText('2.5 × 5 м')).toBeInTheDocument();
  expect(api.levelAvailability).not.toHaveBeenCalled();
  expect(api.createReservation).not.toHaveBeenCalled();
  expect(screen.queryByRole('button',{name:'Забронировать'})).not.toBeInTheDocument();
});
it('creates infrastructure through normal form',async()=>{
  vi.spyOn(api,'createParkingLot').mockResolvedValue({...lot,id:'new',code:'DEMO',name:'Новая'});
  render(<InfrastructurePage token="token" onUnauthorized={()=>{}}/>);
  await screen.findByRole('option',{name:'Парковка ВГУ'});
  fireEvent.change(screen.getByLabelText('Код'),{target:{value:'DEMO'}});
  fireEvent.change(screen.getByLabelText('Название'),{target:{value:'Новая'}});
  fireEvent.click(screen.getByRole('button',{name:'Сохранить'}));
  await waitFor(()=>expect(api.createParkingLot).toHaveBeenCalledWith('token',expect.objectContaining({code:'DEMO',name:'Новая'})));
  await screen.findByText('Изменения сохранены');
});
it('rejects empty infrastructure forms before sending request',async()=>{
  const create=vi.spyOn(api,'createParkingLot');
  render(<InfrastructurePage token="token" onUnauthorized={()=>{}}/>);
  await screen.findByRole('option',{name:'Парковка ВГУ'});
  fireEvent.click(screen.getByRole('button',{name:'Сохранить'}));
  expect(await screen.findByText(/Укажите код парковки/)).toBeInTheDocument();
  expect(create).not.toHaveBeenCalled();
});
it('keeps prototype authentication and access local in iteration two',async()=>{
  if(iteration!==2)return;
  const login=vi.spyOn(api,'login');const register=vi.spyOn(api,'register');
  render(<App/>);
  fireEvent.change(screen.getByLabelText('Макет роли'),{target:{value:'admin'}});
  fireEvent.click(screen.getByRole('button',{name:'Пользователи'}));
  await screen.findByRole('option',{name:/Иванов Иван/});
  expect(api.adminUsers).not.toHaveBeenCalled();
  expect(screen.getByRole('button',{name:'Сохранить доступ'})).toBeDisabled();
  fireEvent.click(screen.getByRole('button',{name:'Выйти'}));
  expect(screen.getByRole('button',{name:'Войти'})).toBeDisabled();
  fireEvent.click(screen.getByRole('button',{name:'Открыть макет кабинета'}));
  expect(login).not.toHaveBeenCalled();expect(register).not.toHaveBeenCalled();
});
