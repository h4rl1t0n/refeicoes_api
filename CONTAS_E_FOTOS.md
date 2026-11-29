# Contas e fotos

A API agora exige `Authorization: Bearer <token>` nos endpoints `/api/**`, exceto cadastro, login (POST) e leitura das imagens normalizadas (GET). O catálogo de receitas e categorias continua compartilhado; favoritos e compras pertencem à conta autenticada. Não há parâmetro de usuário fornecido pelo cliente para acessar esses dados.

## Uso

1. Inicie o PostgreSQL e a API. A migração `schema-item-ids.sql` é aplicada antes do Hibernate, sem apagar os registros existentes.
2. Recompile o aplicativo: foram adicionados os plugins `image_picker` e `flutter_secure_storage`. Hot reload não registra plugins nativos.
3. Crie uma conta pela tela inicial. Na opção Minha conta é possível sair; a sessão também é revogada no servidor.
4. Abra a edição de receita e toque em Trocar imagem: câmera, galeria e catálogo estão disponíveis.

## Endpoints

- `POST /api/auth/cadastrar`: `{nome, email, senha}`; senha de 10 a 128 caracteres.
- `POST /api/auth/entrar`: `{email, senha}`.
- `GET /api/auth/me`: dados da conta autenticada.
- `POST /api/auth/sair`: revoga o token atual.
- `POST /api/imagens`: multipart, campo `arquivo`, até 8 MB; retorna `{url}`.
- `GET /api/imagens/{uuid}.jpg`: foto normalizada, compartilhada com o catálogo.

O Swagger possui o botão Authorize para informar o token. As sessões duram 30 dias; o banco guarda apenas o hash do token. Senhas usam PBKDF2-HMAC-SHA256 com sal individual e 600 mil iterações. O aplicativo guarda a sessão no armazenamento seguro da plataforma.

## Migração dos dados antigos

O indicador global `receita.favorito` e os itens de compras antigos sem `usuario_id` são preservados no banco. Eles não são associados automaticamente à primeira conta criada. As consultas da nova API retornam somente favoritos e compras associados ao usuário autenticado.

## Fotos e implantação

A API valida o conteúdo da imagem, aceita JPEG/PNG, limita a 20 megapixels e regrava JPEG com até 1600 pixels no maior lado. O nome original não é usado como caminho. Os arquivos ficam em `./uploads/imagens`; configure `IMAGENS_PASTA` com um diretório persistente no servidor. Não use diretório temporário em hospedagens que apagam o disco a cada deploy. Para acesso remoto com contas, publique a API sob HTTPS.

Android usa o seletor do sistema e não precisa de permissão ampla de armazenamento. iOS possui as descrições de câmera/galeria e os entitlements de Keychain no projeto. O mínimo do projeto foi ajustado para iOS 15, exigido pela versão resolvida do image_picker_ios. O seletor oferece recuperação de foto quando o Android encerra a atividade durante a seleção.

## Validação

Testes de serviço cobrem autenticação, revogação e expiração de tokens, isolamento entre usuários e normalização de uploads. Testes de filtro cobrem requisições anônimas, caminhos codificados e limite de tentativas. A validação de câmera/galeria e do armazenamento seguro exige uma compilação nativa e teste no dispositivo.
