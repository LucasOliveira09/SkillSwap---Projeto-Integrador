# Demonstração da negociação de habilidades

Roteiro da implementação auditada em 23/11/2026. Consulte os contratos completos em [backend](backend.md#negociação-conversa-e-reputação), os status em [documentação da API](documentacao-api.md) e as evidências em [regras de negócio](regras-negocio.md). Os exemplos abaixo são **requisições e recortes ilustrativos do contrato**, não respostas capturadas. Os exemplos reais anteriores estão na coleção Postman; novas respostas devem ser salvas após execução.

Use exclusivamente API local com banco de demonstração. HTTP Basic funciona sem obter JWT: profissional `profissional@skillswap.dev` e cliente `cliente@skillswap.dev`, ambos com senha local `Usuario@Teste2026`. JWT permanece disponível ao Angular. Substitua os placeholders pelos IDs dos retornos; nunca use IDs fixos da coleção como se já existissem em outra base.

| Etapa | Ator, método e recurso | Corpo JSON / resposta esperada |
| --- | --- | --- |
| 1. Disponibilizar oferta | Profissional: POST `/api/anuncios` | `{"titulo":"Aulas de violão","descricao":"Aulas individuais","categoria":"AULAS","cidade":"Florianópolis","modalidade":"VENDA","preco":80}` → 201 + Location; guardar `id` |
| 2. Abrir contato | Cliente: POST `/api/conversas` | `{"destinatarioId":<profissionalId>,"anuncioId":<anuncioId>}` → 201 se criada ou 200 se reutilizada; guardar `id` da conversa |
| 3. Conversar | Participante: POST `/api/conversas/{id}/mensagens` | `{"conteudo":"Podemos combinar os horários?","anuncioId":<anuncioId>}` → 201 + Location; GET da mesma coleção mostra o histórico |
| 4. Propor | Cliente: POST `/api/conversas/{id}/propostas` | `{"anuncioId":<anuncioId>,"servico":"Aulas de violão","escopo":"Quatro aulas individuais","formaPagamento":"PARCELADO","valor":320,"parcelas":4,"duracao":"1 mês"}` → 201 + Location; guardar `id` da proposta |
| 5. Aceitar | Profissional: PATCH `/api/propostas/{id}` | `{"status":"ACEITA"}` → 200, `status: ACEITA`; acordo e evento são persistidos na mesma transação |
| 6. Encontrar acordo | Participante: GET `/api/acordos` | 200, `{itens:[...],pagina,...}`; selecionar o item cujo `propostaId` corresponde ao passo 4, guardar `id` |
| 7. Primeira confirmação | Profissional: PATCH `/api/acordos/{id}` | `{"status":"CONCLUIDO"}` → 200; `status: EM_ANDAMENTO`, `conclusaoConfirmadaAnunciante: true` |
| 8. Segunda confirmação | Cliente: PATCH `/api/acordos/{id}` | Mesmo corpo → 200; `status: CONCLUIDO`, ambas as confirmações verdadeiras e `concluidoEm` preenchido |
| 9. Avaliar | Cliente: POST `/api/acordos/{id}/avaliacoes` | `{"nota":5,"notaAnuncio":4,"depoimento":"Serviço realizado conforme combinado"}` → 201 + Location; apenas o cliente proponente avalia nesta fase |
| 10. Conferir | Participante: GET `/api/acordos/{id}/eventos`; público: GET `/api/anuncios/{id}/avaliacoes` | 200; eventos ordenados e avaliação visível enquanto perfil/anúncio estiverem públicos e avaliação não moderada |

Para demonstrar troca, no passo 1 usar `modalidade:TROCA`, `habilidadeDesejada` e omitir preço. No passo 4 usar `formaPagamento:TROCA`, descrever serviço/escopo e omitir `valor`/`parcelas`. A plataforma não processa pagamentos em nenhuma modalidade.

## Casos inválidos e caminhos alternativos

- Profissional propondo no próprio anúncio pela entrada legada: 400. Conversa consigo mesmo: 400. Proposta no chat exige anúncio do destinatário, ativo, não demonstrativo e com perfil público.
- Terceiro lendo ou escrevendo em conversa/acordo: 403. Sem credenciais em recurso privado: 401. ID inexistente: 404.
- Proponente tentando aceitar: 403. Proposta pendente pode ser recusada pelo profissional (`RECUSADA`) ou cancelada pelo proponente (`CANCELADA`). Novo aceite/recusa de proposta encerrada: 409.
- Apenas uma confirmação não libera avaliação: POST avaliação retorna 409. Nota fora de 1–5: 400. Avaliação duplicada: 409. Profissional tentando avaliar o cliente: 403.
- Participante pode cancelar acordo em andamento com PATCH `{"status":"CANCELADO"}`. Acordo encerrado não pode ser concluído/cancelado novamente: 409. Cancelamento mantém proposta, mensagens e eventos; não é DELETE.
- Termos vencidos, parcelas inválidas e troca com dinheiro: 400. Proposta ativa duplicada do mesmo cliente/anúncio: 409.
- Aceites concorrentes da mesma proposta são serializados pelo anúncio e geram apenas um acordo. Negociações de outros clientes permanecem independentes. Conclusões concorrentes usam bloqueio do acordo e preservam ambas as confirmações.
- Chat canônico usa o **ID de Conversa**, diferente do ID da proposta. `/api/propostas/{id}/conversa` resolve clientes legados. Desde 02/12/2026 o autor pode editar ou apagar a própria mensagem de chat (PUT/DELETE `/api/conversas/{id}/mensagens/{mensagemId}`); mensagens de proposta e de acordo continuam imutáveis (409).

## Evidência e demonstração

`NegociacaoControllerTest`, `ConversaAnuncioTest`, `AceiteConcorrentePropostaTest`, `ConclusaoConcorrenteAcordoTest` e `RegrasNegocioServiceTest` cobrem transições, autorização, persistência JPA e casos inválidos. O perfil de testes aplica Flyway e valida o schema; não comprova sobrevivência a reinício do processo MySQL. O teste opt-in `AceiteMysqlIsoladoTest` exige schema descartável e ficou pendente nesta rodada; comandos em [requisitos da entrega](requisitos-entrega.md).

Na apresentação, executar as pastas 01 a 09 da coleção em ordem, selecionar uma imagem no upload da pasta 10 antes de executá-la e usar a pasta 11 para edição/exclusão com as regras de histórico. Roteiro completo: [roteiro-apresentacao.md](roteiro-apresentacao.md). Mostrar o código HTTP e os campos de confirmação, abrir GET do acordo entre as duas confirmações e salvar as respostas reais. Para repetir o ciclo usar anúncio novo; uma proposta aceita não volta a pendente. Para reutilizar base com vários acordos, conferir sempre `propostaId` em vez de selecionar arbitrariamente o primeiro item.
