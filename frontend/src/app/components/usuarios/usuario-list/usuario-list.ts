import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { RolUsuario, ROLES_USUARIO, Usuario } from '../../../models/usuario.interface';
import { AuthService } from '../../../services/auth.service';
import { NotificacionService } from '../../../services/notificacion.service';
import { UsuarioService } from '../../../services/usuario.service';
import { obtenerMensajeError } from '../../../utils/http-error';
import { ListadoPaginado } from '../../../utils/listado-paginado';
import { BarraBusqueda } from '../../shared/barra-busqueda/barra-busqueda';
import { DialogoConfirmacion } from '../../shared/dialogo-confirmacion/dialogo-confirmacion';
import { EncabezadoPagina } from '../../shared/encabezado-pagina/encabezado-pagina';
import { EstadoVacio } from '../../shared/estado-vacio/estado-vacio';
import { IndicadorCarga } from '../../shared/indicador-carga/indicador-carga';
import { Insignia } from '../../shared/insignia/insignia';
import { Paginacion } from '../../shared/paginacion/paginacion';

@Component({
  selector: 'app-usuario-list',
  imports: [
    RouterLink,
    FormsModule,
    EncabezadoPagina,
    BarraBusqueda,
    EstadoVacio,
    Insignia,
    DialogoConfirmacion,
    IndicadorCarga,
    Paginacion,
  ],
  templateUrl: './usuario-list.html',
})
export class UsuarioList {
  private usuarioService = inject(UsuarioService);
  private notificacion = inject(NotificacionService);
  readonly correoActual = inject(AuthService).correoUsuario;

  readonly roles = ROLES_USUARIO;

  readonly listado = new ListadoPaginado<Usuario, RolUsuario>(
    (consulta) => this.usuarioService.listarPaginado(consulta),
    { ordenarPor: 'nombres', direccion: 'asc' },
  );

  readonly usuarioAEliminar = signal<Usuario | null>(null);
  readonly eliminando = signal(false);

  esUsuarioActual(usuario: Usuario): boolean {
    return usuario.correo === this.correoActual();
  }

  iniciales(usuario: Usuario): string {
    return `${usuario.nombres.charAt(0)}${usuario.apellidos.charAt(0)}`.toUpperCase();
  }

  confirmarEliminacion() {
    const usuario = this.usuarioAEliminar();
    if (!usuario) {
      return;
    }
    this.eliminando.set(true);
    this.usuarioService.eliminar(usuario.id).subscribe({
      next: () => {
        this.notificacion.exito(`Se eliminó la cuenta de ${usuario.nombres} ${usuario.apellidos}.`);
        this.eliminando.set(false);
        this.cerrarDialogo();
        this.listado.recargar();
      },
      error: (err) => {
        this.eliminando.set(false);
        this.cerrarDialogo();
        this.notificacion.error(obtenerMensajeError(err), 'No se pudo eliminar');
      },
    });
  }

  cerrarDialogo() {
    this.usuarioAEliminar.set(null);
  }
}
