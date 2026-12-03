import { Service } from '@angular/core';
import { Usuario, UsuarioRequest } from '../models/usuario.interface';
import { CrudService } from './crud.service';

@Service()
export class UsuarioService extends CrudService<Usuario, UsuarioRequest> {
  protected override readonly recurso = 'usuarios';
  protected override readonly parametroFiltro = 'rol';

  perfil() {
    return this.http.get<Usuario>(`${this.url}/me`);
  }
}
