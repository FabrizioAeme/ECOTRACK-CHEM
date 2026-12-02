import { Routes } from '@angular/router';
import { UsuarioForm } from './usuario-form/usuario-form';
import { UsuarioList } from './usuario-list/usuario-list';

export const USUARIOS_ROUTES: Routes = [
  { path: '', component: UsuarioList, title: 'Usuarios | EcoTrack Chem' },
  { path: 'nuevo', component: UsuarioForm, title: 'Nuevo usuario | EcoTrack Chem' },
  { path: ':id/editar', component: UsuarioForm, title: 'Editar usuario | EcoTrack Chem' },
];
