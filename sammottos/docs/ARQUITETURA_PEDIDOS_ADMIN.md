# SAM MOTOS — Pedidos, aprovação e WhatsApp pessoal

## Decisão de produto

O número comercial usa WhatsApp pessoal. **Não** há API oficial para observar leitura, reações 👍 ou respostas desse aplicativo. Não fazer scraping, automação do WhatsApp Web nem inferir aprovação por leitura.

## Fluxo do cliente

1. Cliente informa moto, sintomas, contato e preferência de agendamento.
2. Backend autenticado cria pedido `pending` com identificador opaco e token de acompanhamento exclusivo do cliente. Não marcar como enviado pelo WhatsApp automaticamente.
3. Aplicativo abre `wa.me` com resumo e ID do pedido; cliente precisa enviar a mensagem manualmente.
4. Aplicativo consulta backend e exibe status real, nunca deduzido do WhatsApp.

## Estados e transições

- `pending`: aguardando análise
- `reviewing`: em avaliação
- `approved`: orçamento aprovado pelo proprietário
- `scheduled`: agendamento confirmado pela oficina
- `completed`: serviço concluído
- `cancelled`: cancelado

Somente administrador autenticado pode mudar estado, valores e datas confirmadas. Toda transição deve registrar autor, instante e motivo; o cliente só lê seu próprio pedido.

## Implementação sugerida: Firebase

- Firebase Authentication: e-mail e senha do proprietário; exigir verificação de e-mail e MFA quando disponível.
- Firestore: coleção `orders` com IDs não sequenciais, `ownerUid`/token de acesso para o cliente, status, moto, sintomas, valores e timestamps.
- Cloud Functions/servidor: valida transições e alterações de preço. **Nunca** confiar em sinalizador de administrador enviado pelo app.
- Firestore Security Rules: bloquear todas as gravações de clientes nos campos de status, preço, agenda e permissões. Permitir leituras somente por identidade/token autorizado; evitar listagem pública.
- `admins/{uid}`: atribuição de permissão feita fora do aplicativo, por operador confiável. Não permitir autocadastro administrativo.
- FCM opcional: notificação quando status mudar.

## Cuidados com dados

Nome, telefone, placa e detalhes de serviço são dados pessoais. Limitar acesso, prazo de retenção e exposição em logs. Não incluir credenciais ou chaves administrativas no GitHub. Configuração de projeto Firebase do cliente Android não substitui regras de segurança no servidor.

## Etapas de entrega

1. Criar projeto Firebase de propriedade da oficina e habilitar Authentication, Firestore e regras restritivas.
2. Criar conta administrativa do proprietário; vincular UID por processo seguro.
3. Integrar criação e consulta de pedidos no Android.
4. Construir painel administrativo com login, fila, revisão, aprovação, agenda e histórico.
5. Testar regras com emuladores: cliente não pode aprovar pedidos, trocar preços ou ler dados de terceiros.
6. Testar APK em dispositivo real e publicação.

**Até concluir a integração:** o APK apenas prepara mensagem para WhatsApp. Não há sincronização automática de status nem painel administrativo disponível.