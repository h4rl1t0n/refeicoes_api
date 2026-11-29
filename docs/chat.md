# Respostas, fotos e conversas silenciadas

## Usar no app

- Toque na seta de resposta de uma mensagem. A mensagem original aparece acima
  do campo de texto e pode ser cancelada no botão de fechar. A resposta enviada
  inclui uma citação do texto, receita ou foto original.
- Toque na câmera para escolher câmera ou galeria. Confira a prévia, escreva uma
  legenda se desejar e envie. Fotos e receitas são anexos alternativos. A foto
  permanece selecionada se o envio falhar; tentar novamente usa o mesmo ID de
  envio. Toque na foto recebida para ampliar e usar zoom.
- Toque no sino da conversa para silenciar ou reativar os avisos. A preferência
  fica salva para aquela pessoa e também aparece na lista de conversas.

## API e banco

`POST /api/chat/conversas/{id}/mensagens` aceita `respostaId` opcional.
A referência precisa pertencer à mesma conversa e não pode ser acessada por
terceiros. A resposta retorna `resposta: {id, remetenteId, resumo}`, sem montar
citações recursivas.

`POST /api/chat/conversas/{id}/fotos` recebe multipart com `arquivo`, `clienteId`
(UUID), `texto` opcional e `respostaId` opcional. Valida e normaliza JPEG/PNG com
os mesmos limites das fotos de receitas: até 8 MB, até 20 MP e saída JPEG até
1600 pixels. Cria uma mensagem `FOTO`; repetir `clienteId` retorna a mensagem
existente. Em rollback, remove o arquivo criado.

As fotos ficam em `uploads/chat`, separadas das imagens públicas do catálogo.
A pasta pode ser configurada por `app.chat.fotos.pasta`.
`GET /api/chat/conversas/{id}/mensagens/{mensagem}/foto` exige Bearer válido e
participação na conversa. A resposta usa `Cache-Control: no-store`. O Flutter
busca os bytes pela API autenticada, sem colocar credenciais em URLs.

`PUT /api/chat/conversas/{id}/preferencias` recebe `{"silenciada":true}` ou
`false`. O silêncio é individual: não apaga mensagens, não marca como lidas e
não altera a preferência do outro participante. O servidor verifica o silêncio
antes de agendar e imediatamente antes de enviar cada push. Avisos que já
foram entregues ao Android antes do silêncio não são recolhidos.

A migração adiciona `silenciada_a`, `silenciada_b`, `foto_nome` e `resposta_id`,
preservando o histórico. Reinicie a API antes de executar o app atualizado.

## Verificação manual

Com duas contas, envie texto e receita e responda a cada um. Envie uma foto com
legenda e responda à foto. Confira citações, ampliação da foto e histórico após
reabrir o app. Desative a conexão durante o envio e tente novamente para conferir
que a mensagem não duplica. Silencie no destinatário e envie pelo remetente:
a mensagem deve aparecer no histórico sem gerar novo aviso. Reative o sino e
repita em segundo plano. A outra conta deve manter sua própria preferência.
