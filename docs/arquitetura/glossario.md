# Glossário (linguagem ubíqua)

Os termos abaixo aparecem com o mesmo nome em classes, métodos e testes. Regras são **didáticas**, não protocolo clínico.

| Termo | Significado | Onde aparece no código |
|---|---|---|
| Bolsa | Unidade de hemocomponente coletada e controlada pelo estoque. Raiz do agregado | `estoque.negocio.dominio.Bolsa` |
| Código da bolsa | Identificador único da bolsa, sem espaços nas pontas e em maiúsculas | `CodigoBolsa` |
| Tipo de componente (hemocomponente) | Concentrado de hemácias, plasma, plaquetas ou crioprecipitado | `compartilhado.dominio.TipoComponente` |
| Tipo sanguíneo | Grupo ABO mais fator Rh | `compartilhado.dominio.TipoSanguineo` |
| Volume (mL) | Volume da bolsa, de 1 a 10000 mL | `VolumeMl` |
| Data de coleta | Dia em que a bolsa foi coletada; nunca no futuro | `Validade.dataColeta()` |
| Validade | Período entre a coleta e o vencimento. A bolsa está **vencida** quando o vencimento é hoje ou já passou | `Validade` |
| Prazos de validade | Dias de validade por tipo de componente (35/365/5/365, configuráveis) | `PrazosDeValidade` |
| Situação da bolsa | `DISPONIVEL`, `DESCARTADO`, `ENTREGUE`, `RECEBIDA`, `BLOQUEADA`, `UTILIZADA` | `StatusBolsa` |
| Descarte por validade | Retirada automática de bolsa disponível vencida, preservando o registro | `Bolsa.descartarPorValidade` |
| Alerta de validade / limiar | Aviso único por bolsa quando faltam N dias (5 e 2) para o vencimento | `LimiaresDeAlerta`, `AlertaDeValidade` |
| Compatibilidade de hemácias | Regra ABO/Rh: quem pode doar hemácias para quem | `alocacao.negocio.dominio.CompatibilidadeHemacias` |
| FEFO | *First expire, first out*: a bolsa que vence primeiro é sugerida primeiro | `SugestaoDeBolsasCompativeis` |
| Requisição (hospitalar) | Pedido de um hospital por N bolsas de um componente e tipo | `requisicao.negocio.dominio.Requisicao` |
| Situação da requisição | `SOLICITADA`, entregas/recebimentos/utilizações parciais e totais, `RECEBIMENTO_PENDENTE`, `NAO_CONFORME` | `StatusRequisicao`, `PoliticaDeSituacao` |
| Resumo do atendimento | Contagem de entregas, recebimentos e utilizações de uma requisição | `ResumoDoAtendimento` |
| Entrega (atestação de entrega) | Registro manual de que uma bolsa foi entregue ao hospital da requisição | `expedicao.negocio.dominio.Entrega` |
| Prazo de confirmação | Instante limite para o hospital confirmar o recebimento | `Entrega.prazoConfirmacao` |
| Recebimento | Confirmação do hospital com condição `INTEGRA` ou `NAO_CONFORME` (exige observação) | `Entrega.receber` |
| Utilização | Registro do uso de uma bolsa recebida íntegra | `Entrega.utilizar` |
| Confirmação atrasada | Entrega sem recebimento após o prazo; gera alerta único | `Entrega.alertarAtraso` |
| Evento da bolsa (histórico) | Fato imutável do ciclo da bolsa, com instante UTC e origem | `rastreabilidade.negocio.dominio.EventoBolsa` |
| Origem | Quem causou o fato (`PERFIL:...`, `SISTEMA:...`) | `EventoBolsa.origem` |
| Usuário / Perfil | Pessoa cadastrada e seu papel: gestor, operador de logística, hospital | `acesso.negocio.dominio` |
