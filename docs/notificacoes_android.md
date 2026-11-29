# Notificações do chat no Android

## Ativar no servidor

1. No Firebase Console do mesmo projeto usado pelo Android, abra **Configurações
   do projeto → Contas de serviço → Gerar nova chave privada**.
2. Guarde o arquivo somente no servidor, por exemplo em `secrets/firebase-admin.json`
   dentro do projeto da API. Essa pasta é ignorada pelo Git. Não use o
   `google-services.json` do Android como credencial Admin.
3. Configure as variáveis de ambiente no processo que inicia a API:

```powershell
$env:FIREBASE_PUSH_ENABLED = 'true'
$env:FIREBASE_CREDENTIALS = 'C:\caminho\secrets\firebase-admin.json'
.\mvnw.cmd spring-boot:run
```

No IntelliJ, configure as mesmas variáveis na configuração de execução da API.
Alternativamente, use Application Default Credentials com
`GOOGLE_APPLICATION_CREDENTIALS` e deixe `FIREBASE_CREDENTIALS` vazio.
`FIREBASE_PROJECT_ID` é opcional se a credencial já identifica o projeto.
O projeto Firebase precisa ter a API Firebase Cloud Messaging HTTP v1 habilitada.

Por padrão `FIREBASE_PUSH_ENABLED=false`: o chat e o registro de dispositivos
funcionam sem credencial, mas os avisos não são enviados. Se habilitar com
credencial ausente ou ilegível, a inicialização falha para indicar a configuração
incorreta. Reinicie a API após configurar. A migração cria `dispositivo_push` sem
alterar mensagens ou contas existentes.

## Dispositivos e sessões

- `PUT /api/notificacoes/dispositivo`: Bearer da sessão + corpo `{"token":"FID","tipoAlvo":"FID"}`.
- `DELETE /api/notificacoes/dispositivo`: Bearer da sessão, sem corpo.

Os endpoints usam o usuário autenticado; não aceitam um usuário de destino no
cadastro. Há um token ativo por sessão e um registro por token FCM. Registrar o
mesmo token em outra sessão transfere o vínculo. A renovação substitui o token
anterior da sessão. O logout exclui a sessão e seu dispositivo por chave
estrangeira com `ON DELETE CASCADE`. Sessões expiradas são excluídas da consulta
de destinatários. Outros dispositivos da mesma conta continuam cadastrados.

O Flutter usa `register()`, `onRegistered`, `unregister()` e `onUnregistered`.
O identificador retornado é um Firebase Installation ID (FID), enviado à API
com `tipoAlvo=FID`. O Admin SDK 9.12.0 usa `setFid()` para esses registros.
Registros anteriores continuam com `tipo_alvo=TOKEN` e usam o destino legado;
a migração preserva os cadastros existentes. Clientes antigos podem omitir
`tipoAlvo`, que assume `TOKEN`. Não se deve enviar um FID como token FCM legado.

O Android registra o token após entrar/restaurar a sessão e quando o FCM renova
o token. Repete o registro ao retornar ao app ou usar a tela de notificações se
uma tentativa falhou. Ao revogar a permissão, remove o vínculo na próxima abertura.
Requisições usam o Bearer capturado no início para não misturar contas na fila.

## Envio

Mensagens novas de texto e receitas publicam um evento após a gravação.
O listener executa somente depois do commit e envia em uma fila separada.
Repetir o mesmo `clienteId` não gera novo evento ou notificação. O remetente não
recebe o próprio aviso. Falhas do Firebase não desfazem a mensagem salva.

O aviso contém nome do remetente e trecho do texto ou título da receita. O
payload inclui `tipo`, `conversaId`, `mensagemId` e `usuarioId`. Usa somente a
configuração Android, canal `mensagens`, ícone `ic_notificacao` e validade de uma
hora. O app reconsulta a API para validar o acesso ao abrir a conversa.
Tokens com resposta `UNREGISTERED` são removidos; erros temporários preservam o
cadastro. Não são registrados tokens nem o conteúdo de mensagens nos logs.

A fila tem dois workers e capacidade para 100 avisos pendentes. É uma fila em
memória: reiniciar a API ou saturar a fila pode perder avisos pendentes, mas o
histórico do chat permanece salvo. Não há retentativa persistente nesta etapa.

## Teste completo

1. Inicie a API com as credenciais configuradas e instale o app Android atualizado.
2. Entre com duas contas, em dois dispositivos/emuladores com Google Play Services.
3. Em cada conta, permita notificações. Em **Minha conta → Notificações**,
   confirme o status de registro do dispositivo.
4. Deixe o destinatário em segundo plano e envie texto e receita pelo outro app.
5. Toque nos avisos e confira a abertura da conversa e o histórico.
6. Repita com o destinatário em primeiro plano e após fechar normalmente o app.
7. Saia da conta destinatária e confira que o dispositivo foi removido no banco.
8. Entre com outra conta no mesmo aparelho e confira o recebimento só nessa conta.

O iOS não é inicializado e não foi configurado nesta etapa.
