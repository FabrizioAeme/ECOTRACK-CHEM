import { OpcionCatalogo } from './opcion-catalogo.interface';

export type RolUsuario = 'ADMINISTRADOR' | 'OPERADOR_LABORATORIO' | 'AUDITOR_AMBIENTAL';

export interface Usuario {
  id: number;
  nombres: string;
  apellidos: string;
  correo: string;
  rol: RolUsuario;
}

export interface UsuarioRequest {
  nombres: string;
  apellidos: string;
  correo: string;
  clave: string | null;
  rol: RolUsuario;
}

export const ROLES_USUARIO: OpcionCatalogo<RolUsuario>[] = [
  {
    valor: 'ADMINISTRADOR',
    etiqueta: 'Administrador',
    color: 'dark',
    icono: 'bi-shield-lock',
    descripcion: 'Gestiona usuarios y puede eliminar registros',
  },
  {
    valor: 'OPERADOR_LABORATORIO',
    etiqueta: 'Operador de laboratorio',
    color: 'info',
    icono: 'bi-person-gear',
    descripcion: 'Registra insumos, lotes y residuos',
  },
  {
    valor: 'AUDITOR_AMBIENTAL',
    etiqueta: 'Auditor ambiental',
    color: 'success',
    icono: 'bi-clipboard-check',
    descripcion: 'Audita lotes y revisa la disposición de residuos',
  },
];
