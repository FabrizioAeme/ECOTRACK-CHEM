import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../environments/environment';
import { UsuarioService } from './usuario.service';

describe('UsuarioService', () => {
  function preparar() {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    return { servicio: TestBed.inject(UsuarioService), backend: TestBed.inject(HttpTestingController) };
  }

  it('filtra el listado paginado por rol', () => {
    const { servicio, backend } = preparar();

    servicio
      .listarPaginado({ buscar: 'ana', filtro: 'AUDITOR_AMBIENTAL', pagina: 0, tamanio: 10, ordenarPor: 'nombres', direccion: 'asc' })
      .subscribe();

    const peticion = backend.expectOne((r) => r.url === `${environment.apiUrl}/api/v1/usuarios/paginado`);
    expect(peticion.request.params.get('rol')).toBe('AUDITOR_AMBIENTAL');
    expect(peticion.request.params.get('buscar')).toBe('ana');
    peticion.flush({ contenido: [], pagina: 0, tamanio: 10, totalElementos: 0, totalPaginas: 0, primera: true, ultima: true });
    backend.verify();
  });

  it('registra, actualiza y elimina usuarios con los métodos HTTP correctos', () => {
    const { servicio, backend } = preparar();
    const datos = { nombres: 'Ana', apellidos: 'Torres', correo: 'ana@eco.com', clave: 'clave123', rol: 'OPERADOR_LABORATORIO' as const };

    servicio.crear(datos).subscribe();
    const crear = backend.expectOne(`${environment.apiUrl}/api/v1/usuarios`);
    expect(crear.request.method).toBe('POST');
    expect(crear.request.body).toEqual(datos);
    crear.flush({ id: 5, ...datos });

    servicio.actualizar(5, { ...datos, clave: null }).subscribe();
    const actualizar = backend.expectOne(`${environment.apiUrl}/api/v1/usuarios/5`);
    expect(actualizar.request.method).toBe('PUT');
    expect(actualizar.request.body.clave).toBeNull();
    actualizar.flush({ id: 5, ...datos });

    servicio.eliminar(5).subscribe();
    const eliminar = backend.expectOne(`${environment.apiUrl}/api/v1/usuarios/5`);
    expect(eliminar.request.method).toBe('DELETE');
    eliminar.flush(null);

    backend.verify();
  });

  it('consulta el perfil del usuario autenticado', () => {
    const { servicio, backend } = preparar();
    servicio.perfil().subscribe();
    const peticion = backend.expectOne(`${environment.apiUrl}/api/v1/usuarios/me`);
    expect(peticion.request.method).toBe('GET');
    peticion.flush({ id: 1, nombres: 'Admin', apellidos: 'Eco', correo: 'admin@ecotrackchem.com', rol: 'ADMINISTRADOR' });
    backend.verify();
  });
});
