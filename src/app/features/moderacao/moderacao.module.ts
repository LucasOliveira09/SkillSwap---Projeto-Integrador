import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { SharedModule } from '../../shared/shared.module';
import { DenunciasComponent } from './pages/denuncias/denuncias.component';
import { PatrociniosComponent } from './pages/patrocinios/patrocinios.component';

const routes: Routes = [
  { path: 'denuncias', title: 'Moderação de conteúdo | SkillSwap', component: DenunciasComponent },
  { path: 'patrocinios', title: 'Destaques pagos | SkillSwap', component: PatrociniosComponent },
];

/** Fila de moderação (perfil ADMIN no backend), carregada em /moderacao. */
@NgModule({
  declarations: [DenunciasComponent, PatrociniosComponent],
  imports: [SharedModule, RouterModule.forChild(routes)],
})
export class ModeracaoModule {}
