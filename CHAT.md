# Chat individual

O chat usa as contas e sessões existentes. O catálogo de receitas continua compartilhado. Somente os dois participantes podem consultar uma conversa, enviar mensagens ou atualizar seu cursor de leitura.

## No aplicativo

- Abra o ícone de conversas na página inicial; o indicador mostra o total de mensagens não lidas.
- Toque em Nova conversa e busque uma pessoa pelo nome. A busca exige pelo menos duas letras e não retorna emails.
- Envie texto ou use o botão de receita para anexar um cartão.
- Também é possível abrir uma receita e tocar no ícone de compartilhar para escolher o destinatário.
- Cartões abrem a versão atual da receita. Se ela for excluída, o histórico mantém o título e a imagem como referência, mas a abertura fica desabilitada.
- Mensagens anteriores e conversas usam paginação.

## HTTP

Todos os endpoints exigem `Authorization: Bearer <token>`.

- `GET /api/chat/pessoas?busca=Maria`: busca limitada a 20 pessoas; retorna apenas ID e nome.
- `GET /api/chat/conversas?pagina=0`: 30 conversas, com resumo e contador de não lidas.
- `POST /api/chat/conversas`: `{usuarioId}`. Reaproveita a conversa existente do mesmo par.
- `GET /api/chat/conversas/{id}`: resumo da conversa.
- `GET /api/chat/conversas/{id}/mensagens?antes=123`: até 50 mensagens, da mais nova para a mais antiga; `antes` é opcional.
- `POST /api/chat/conversas/{id}/mensagens`: `{clienteId, texto, receitaId}`; `clienteId` é UUID e deve ser reutilizado ao repetir o mesmo envio. Texto ou receita são obrigatórios, com até 4000 caracteres de texto.
- `PUT /api/chat/conversas/{id}/leitura`: `{ultimaMensagemId}`. O cursor deve pertencer à conversa e nunca retrocede.
- `GET /api/chat/nao-lidas`: contador total da conta.

## WebSocket

Endpoint: `/api/chat/ws` (`ws://` no desenvolvimento e `wss://` sob HTTPS). A autenticação usa o cabeçalho Authorization da conexão nativa; o token não aparece na URL.

O servidor emite JSON como `{"tipo":"mensagem","conversaId":12}` depois do commit, somente aos participantes conectados. Os tipos são `conversa`, `mensagem` e `leitura`. O cliente consulta os dados pela API autenticada. O WebSocket não aceita envio de mensagens de chat; o envio usa HTTP para aplicar validação e idempotência.

Conexões são encerradas quando a sessão é revogada ou expira. O servidor revalida a sessão antes de emitir eventos e faz uma verificação periódica. O app encerra a conexão no logout ou em segundo plano, reconecta automaticamente ao retornar e recupera o estado pela API. Não há notificações push.

## Banco e execução

A migração idempotente `schema-item-ids.sql` cria as tabelas e índices do chat, preservando os dados anteriores. Inicie a API com o PostgreSQL acessível e reinicie o app.

Para validar o fluxo, use duas contas em dois dispositivos ou emuladores. Verifique envio de texto, compartilhamento de receita, contador de não lidas e reconexão após interromper a rede.

O serviço WebSocket mantém conexões na memória de uma única instância da API. Se houver várias instâncias, será necessário um barramento compartilhado antes de distribuir o tráfego entre elas. Em proxy reverso, habilite o encaminhamento dos cabeçalhos Upgrade/Connection e timeouts apropriados para WebSocket.
