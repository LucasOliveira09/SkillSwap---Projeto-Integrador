# Evidências das regras de negócio

Auditoria de 23/11/2026. A descrição funcional consolidada permanece em [documentação da API](documentacao-api.md#regras-de-negócio-camada-service) e nas [políticas de avaliações](politica-avaliacoes.md). Esta tabela acrescenta rastreabilidade para a avaliação acadêmica. Testes em `backend/src/test/java/com/skillswap/api/`; implementação em `backend/src/main/java/com/skillswap/api/domain/`.

| ID | Regra e condição | Service responsável | Resultado esperado / HTTP de erro | Teste correspondente |
| --- | --- | --- | --- | --- |
| RN-01 | O anunciante tenta propor no próprio anúncio ou conversar consigo | `PropostaService.criar`, `ConversaService` | Rejeitar, 400; outro cliente pode propor | Novo `RegrasNegocioServiceTest.propostaPropriaERejeitadaMasOutroClientePodePropor`; `ConversaAnuncioTest.naoPermiteContatoComProprioAnuncioOuExemplo` |
| RN-02 | Uma das partes confirma o fim do serviço | `AcordoService.concluir` | Primeira confirmação mantém EM_ANDAMENTO; segunda conclui; encerrado retorna 409 | Novo `RegrasNegocioServiceTest.avaliacaoSoELiberadaDepoisDasDuasConfirmacoes`; `ConclusaoConcorrenteAcordoTest` |
| RN-03 | Cliente tenta avaliar acordo ainda não concluído, ou avalia duas vezes | `AvaliacaoService.criar` | 409; após duas confirmações aceita uma avaliação; profissional tentando avaliar recebe 403 | `RegrasNegocioServiceTest`; `NegociacaoControllerTest.conduzPropostaAcordoConversaConclusaoEAvaliacaoComRecursosRest` |
| RN-04 | Aceite/recusa por pessoa sem autoria do anúncio ou de proposta não pendente | `PropostaService.aceitar/recusar` | 403 por ator; 409 por estado; aceite cria acordo em transação | `NegociacaoControllerTest`; `AceiteConcorrentePropostaTest.doisAceitesSimultaneosCriamApenasUmAcordo` |
| RN-05 | Proposta ativa do mesmo cliente para o mesmo anúncio | `PropostaService` | 409; aceite não encerra negociação de outro cliente | `NegociacaoControllerTest.aceitePreservaNegociacaoDeOutroClienteDoMesmoAnuncio` |
| RN-06 | Termos monetários, troca e parcelas incompatíveis | `PropostaService.validarTermos` | 400; troca não aceita complemento em dinheiro; parcelado exige 2–12 | `ConversaAnuncioTest.propostaNoChatPersisteTermosComParcelamentoLimitado`, `trocaNaoAceitaComplementoEmDinheiroNaProposta` |
| RN-07 | Aceite de proposta cuja validade passou | `PropostaService.aceitar` | 400, solicitação de nova versão | `ConversaAnuncioTest.propostaVencidaNaoPodeSerAceitaMesmoSeAindaConstarPendente` |
| RN-08 | Excluir anúncio ou usuário com vínculos; excluir comentário com respostas | `AnuncioService`, `UsuarioService`, `ComentarioAnuncioService`, `ComentarioPublicacaoService` | 409; preservar histórico/referências | `SegurancaBasicEPainelTest.anuncioComNegociacaoNaoPodeSerExcluidoESemNegociacaoE`, `exclusaoDeUsuarioRespeitaVinculosEPerfil`; testes de comentários em `PerfilControllerTest`/`ConversaAnuncioTest` |
| RN-09 | Edição de avaliação após 24 h, edição prévia, resposta, denúncia ou contestação | `AvaliacaoService.editar` | 409; uma edição válida preserva versão anterior para ADMIN | `NegociacaoControllerTest.permiteUmaEdicaoPeloAutorEGuardaVersaoAnteriorParaModeracao`, `bloqueiaEdicaoDepoisDeVinteEQuatroHoras`, demais testes de bloqueio |
| RN-10 | Contestação por pessoa diferente do avaliado ou fora da janela de 7 dias | `ContestacaoAvaliacaoService` | 403 por ator; 409 por prazo/duplicidade; decisão restrita a moderador | `ModeracaoControllerTest.profissionalContestaAvaliacaoEModeradorDecideSemExporJustificativaPublicamente`, `contestacaoSoPodeSerAbertaNoPrazoEManterPreservaAvaliacaoPublica` |
| RN-11 | Denúncia duplicada ou decisão repetida | `ModeracaoService` | 409; ocultação preserva trecho e retira conteúdo das consultas/médias públicas | `ModeracaoControllerTest.denunciaPodeSerOcultadaSomentePorModeradorSemApagarEvidencia` |

Os dois testes novos chamam diretamente os services e incluem condições positivas e negativas para RN-01 e RN-02/RN-03. A camada HTTP e os códigos são verificados pelos testes MockMvc existentes. As transações são revertidas nos testes; o teste concorrente usa sua base H2 isolada. Nenhuma execução nesta rodada usou dados públicos.

## Consultas personalizadas comprovadas

| Consulta real | API | Testes positivos e negativos |
| --- | --- | --- |
| `AnuncioRepository.pesquisar` — JPQL com categoria, cidade, termo, modalidade, faixa de preço e disponibilidade | GET `/api/anuncios?...` | `IntegracaoAnuncioTest` (filtros e limites); `SegurancaBasicEPainelTest.atualizarAnuncioMantendoAMesmaDisponibilidadeNaoViolaChaveUnica` (persistência da disponibilidade) |
| `UsuarioRepository.buscarProfissionais` — JPQL e countQuery, ofertas públicas e média mínima com amostra | GET `/api/profissionais?...` | `PerfilControllerTest.buscaProfissionaisFiltraOfertasAtivasPorCategoriaModalidadeEPreco`, `buscaProfissionaisRejeitaFaixaDePrecoInvalida`, `filtroDeNotaMinimaIgnoraPerfisSemAmostraSuficienteEValidaLimites` |
| `UsuarioRepository.findByNomeContainingIgnoreCaseOrEmailContainingIgnoreCase` — método derivado | GET `/api/usuarios?busca=` ADMIN | `SegurancaBasicEPainelTest.adminListaUsuariosEVePainelDaPlataforma`; pasta 04 Postman |

As duas primeiras atendem a necessidades de descoberta reais e já existiam. Não foi acrescentada consulta redundante apenas para somar requisitos. Resultados da execução estão em [requisitos da entrega](requisitos-entrega.md).
