# language: pt
# Cenarios executaveis (Cucumber + Spring) do agregado Bolsa.
# Especificacao: docs/arquitetura/sdd-agregado-bolsa.md. Passos: com.hemochain.bdd.PassosDoCicloDaBolsa.
# Regras DIDATICAS, nao clinicas oficiais.
Funcionalidade: Ciclo de vida da bolsa no estoque
  Como gestor do hemocentro
  Eu quero que a bolsa so mude de situacao pelas regras do agregado
  Para que nenhuma bolsa vencida, entregue ou incompativel seja usada por engano

  Cenário: Bolsa vencida é descartada pela verificação de validade
    Dado uma bolsa de "CONCENTRADO_HEMACIAS" "O_NEGATIVO" coletada há 34 dias
    Quando a verificação de validade é executada no dia seguinte
    Então a bolsa fica na situação "DESCARTADO"
    E o histórico da bolsa registra "CADASTRADA, DESCARTADA"

  Cenário: Bolsa entregue não pode ter o cadastro corrigido
    Dado uma bolsa de "CONCENTRADO_HEMACIAS" "O_NEGATIVO" coletada há 1 dias
    E a bolsa foi entregue para uma requisição "A_NEGATIVO"
    Quando o gestor tenta corrigir o volume da bolsa para 300 mL
    Então a correção é recusada por violar a regra do agregado
    E a bolsa continua na situação "ENTREGUE"
    E o histórico da bolsa registra "CADASTRADA, ENTREGA_REGISTRADA"

  Cenário: Sugestão FEFO de hemácias compatíveis
    Dado bolsas de hemácias "A_NEGATIVO" coletada há 1 dias, "O_NEGATIVO" coletada há 30 dias e "A_POSITIVO" coletada há 30 dias
    Quando o gestor pede a sugestão para um receptor "A_NEGATIVO"
    Então a sugestão traz, nesta ordem, "O_NEGATIVO, A_NEGATIVO"
