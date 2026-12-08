# SAM MOTOS — backend seguro (ainda não implantado)

O código contém regras de Firestore e uma função de transição de status. **Não está ativo até a oficina criar e implantar seu projeto Firebase.**

## Configuração

1. Crie um projeto Firebase sob controle do proprietário; habilite Authentication (login por e-mail/senha para o administrador; anônimo para clientes), Firestore e App Check.
2. Crie a conta do proprietário no Firebase Authentication pelo console. **Não reutilize a senha compartilhada em conversas**. Use senha nova e forte.
3. Atribua a custom claim `admin: true` ao UID da conta administrativa **apenas por processo confiável com Firebase Admin SDK**. Não inclua chave de serviço no GitHub.
4. Em `sammottos/firebase`, execute `firebase use --add`, `firebase deploy --only firestore:rules`; em `functions`, execute `npm install`, depois `firebase deploy --only functions` a partir do diretório firebase com configuração apropriada.
5. Configure App Check no Android antes de habilitar as chamadas; teste autenticação, regras e isolamento de pedidos no emulador.
6. Integre o SDK Firebase Android ao app; hoje ele ainda abre WhatsApp sem registrar pedidos remotamente.

## Segurança

O aplicativo cliente **não pode** alterar status, preços ou permissões. O backend exige custom claim administrativa para aprovar. Não há leitura de mensagens ou reações no WhatsApp pessoal. Abrir mensagem não aprova orçamento. Nenhuma senha foi incluída neste repositório.

O login visual por **nome de usuário** poderá ser mapeado a uma conta Firebase Authentication pelo backend. Esse mapeamento ainda não está implementado; não exponha uma função pública de autocadastro de administradores.

**Pendências antes de produção:** provisionamento da conta e projeto Firebase, app Android conectado, interface de login e painel, testes de regras, retenção de dados e notificações.
