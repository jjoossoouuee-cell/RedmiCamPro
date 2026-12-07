# Sam Motto's — aplicativo Android nativo

App de orçamento de oficina de motos, separado do Rotacam. Interface nativa Java, sem HTML/WebView. Cliente escolhe moto, sintomas, descreve problema, informa contato e envia solicitação pelo WhatsApp. Preços de mão de obra são configuráveis pelo proprietário e começam sem valores, para não inventar orçamento. Dados são salvos apenas neste dispositivo.

## Configuração
Na área **Oficina / Configurações**, configure o número comercial no formato 55 + DDD + telefone e os valores dos serviços. O envio abre o WhatsApp com mensagem preenchida; o cliente precisa confirmar o envio. Para pedidos chegarem automaticamente sem WhatsApp, será necessário um backend e integração oficial.

## Compilar
`gradle :app:assembleDebug` a partir desta pasta, ou use o workflow **Sam Motto's APK** em GitHub Actions. O APK é publicado como artefato de build.
