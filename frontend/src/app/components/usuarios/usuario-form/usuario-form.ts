import { Component, computed, DestroyRef, inject, input, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { RolUsuario, ROLES_USUARIO, UsuarioRequest } from '../../../models/usuario.interface';
import { AuthService } from '../../../services/auth.service';
import { NotificacionService } from '../../../services/notificacion.service';
import { UsuarioService } from '../../../services/usuario.service';
import { erroresPorCampo, obtenerMensajeError } from '../../../utils/http-error';
import { claveSegura, coincideCon, soloEspacios } from '../../../utils/validadores';
import { EncabezadoPagina } from '../../shared/encabezado-pagina/encabezado-pagina';
import { ErrorCampo } from '../../shared/error-campo/error-campo';
import { IndicadorCarga } from '../../shared/indicador-carga/indicador-carga';
import { Insignia } from '../../shared/insignia/insignia';
import { SelectorCatalogo } from '../../shared/selector-catalogo/selector-catalogo';

type CampoUsuario = 'nombres' | 'apellidos' | 'correo' | 'rol' | 'clave' | 'confirmarClave';

@Component({
  selector: 'app-usuario-form',
  imports: [ReactiveFormsModule, RouterLink, EncabezadoPagina, ErrorCampo, Insignia, SelectorCatalogo, IndicadorCarga],
  templateUrl: './usuario-form.html',
})
export class UsuarioForm implements OnInit {
  private fb = inject(FormBuilder);
  private usuarioService = inject(UsuarioService);
  private notificacion = inject(NotificacionService);
  private enrutador = inject(Router);
  private destroyRef = inject(DestroyRef);
  private correoActual = inject(AuthService).correoUsuario;

  readonly id = input<string>();
  readonly esEdicion = computed(() => !!this.id());

  readonly roles = ROLES_USUARIO;
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly errorServidor = signal('');
  readonly mostrarClave = signal(false);
  readonly esCuentaPropia = signal(false);

  readonly form = this.fb.group({
    nombres: this.fb.nonNullable.control('', [Validators.required, Validators.maxLength(100), soloEspacios]),
    apellidos: this.fb.nonNullable.control('', [Validators.required, Validators.maxLength(100), soloEspacios]),
    correo: this.fb.nonNullable.control('', [Validators.required, Validators.email, Validators.maxLength(150)]),
    rol: this.fb.control<RolUsuario | null>(null, Validators.required),
    clave: this.fb.nonNullable.control('', [Validators.minLength(6), Validators.maxLength(60), claveSegura]),
    confirmarClave: this.fb.nonNullable.control('', coincideCon('clave')),
  });

  ngOnInit() {
    this.form.controls.clave.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.actualizarConfirmacion());

    if (!this.esEdicion()) {
      this.form.controls.clave.addValidators(Validators.required);
      this.form.controls.confirmarClave.addValidators(Validators.required);
      return;
    }

    this.cargando.set(true);
    this.usuarioService.obtener(Number(this.id())).subscribe({
      next: (usuario) => {
        this.form.patchValue(usuario);
        if (usuario.correo === this.correoActual()) {
          this.esCuentaPropia.set(true);
          this.form.controls.rol.disable();
        }
        this.cargando.set(false);
      },
      error: (err) => {
        this.notificacion.error(obtenerMensajeError(err), 'No se pudo cargar el usuario');
        this.enrutador.navigate(['/usuarios']);
      },
    });
  }

  invalido(campo: CampoUsuario): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  guardar() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.notificacion.advertencia('Revisa los campos marcados en rojo.', 'Formulario incompleto');
      return;
    }

    const valores = this.form.getRawValue();
    const datos: UsuarioRequest = {
      nombres: valores.nombres.trim(),
      apellidos: valores.apellidos.trim(),
      correo: valores.correo.trim().toLowerCase(),
      rol: valores.rol!,
      clave: valores.clave ? valores.clave : null,
    };

    this.guardando.set(true);
    this.errorServidor.set('');
    const peticion = this.esEdicion()
      ? this.usuarioService.actualizar(Number(this.id()), datos)
      : this.usuarioService.crear(datos);

    peticion.subscribe({
      next: (usuario) => {
        const nombre = `${usuario.nombres} ${usuario.apellidos}`;
        this.notificacion.exito(
          this.esEdicion() ? `Se actualizó la cuenta de ${nombre}.` : `Se registró la cuenta de ${nombre}.`,
        );
        this.enrutador.navigate(['/usuarios']);
      },
      error: (err) => {
        this.guardando.set(false);
        this.marcarErroresDelServidor(err);
        this.errorServidor.set(obtenerMensajeError(err, 'No se pudo guardar el usuario.'));
      },
    });
  }

  private actualizarConfirmacion() {
    const confirmar = this.form.controls.confirmarClave;
    if (this.esEdicion()) {
      if (this.form.controls.clave.value) {
        confirmar.addValidators(Validators.required);
      } else {
        confirmar.removeValidators(Validators.required);
      }
    }
    confirmar.updateValueAndValidity();
  }

  private marcarErroresDelServidor(err: unknown) {
    Object.entries(erroresPorCampo(err)).forEach(([campo, mensaje]) => {
      const control = this.form.get(campo);
      control?.setErrors({ servidor: mensaje });
      control?.markAsTouched();
    });
  }
}
