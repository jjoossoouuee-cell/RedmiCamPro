# SAM MOTOS — Oficina Virtual Interativa

## Estado real da implementação (versão incremental)
Aplicativo **Android nativo em Java**, sem HTML ou WebView. O fluxo de orçamento usa quatro etapas, catálogo básico de marcas/modelos, seleção de sintomas e regiões mecânicas, garagem persistida localmente, solicitação de data (sem reserva automática), preços configuráveis localmente e envio de mensagem estruturada pelo WhatsApp.

### Funcionalidades implementadas
- Garagem local usando SharedPreferences: salvar, escolher e limpar motos.
- Seleção de regiões mecânicas por lista, sem fingir seleção 3D.
- Data de preferência de agendamento via DatePicker; **não confirma disponibilidade**.
- Mensagem WhatsApp inclui componentes, sintomas e preferência de data.
- Orçamento sem preço cadastrado: **Sob avaliação**.

### Não implementado
- Modelo 3D fiel da Honda Bros 160, visualizador GLB, raycasting, PBR e modos técnico/explodido. **Não existe modelo 3D licenciado incluído.** Não substituir por geometria fictícia.
- Banco de dados compartilhado, autenticação administrativa segura, gestão remota, sincronização de clientes, confirmação de horários e upload de fotos.
- Projeto iOS compilável e assinado. Há apenas fontes SwiftUI experimentais em ios/.
- Testes em aparelhos reais, teste de instalação e inspeção de todos os fluxos.

### Compilação
GitHub Actions: `.github/workflows/sammottos-android.yml`. Execute workflow e baixe artefato `SamMottos-APK` se a execução terminar com sucesso. A existência de arquivo Java não comprova instalação.

### Próximos passos para o 3D real
1. Obter GLB/GLTF da Honda Bros 160 com licença de uso, geometria e materiais adequados.
2. Inspecionar hierarquia de malhas e atribuir nomes de componentes reais.
3. Integrar visualizador Three.js ou renderizador Android equivalente com raycasting, gestos e LOD.
4. Só habilitar modos técnico/explodido se as malhas forem separadas.
5. Testar GPU, memória e temperatura em aparelhos intermediários.

### Segurança
O painel atual de configurações é local, **não é um painel administrativo autenticado**. Não distribuir como solução de administração multiusuário. WhatsApp abre o aplicativo com mensagem pré-preenchida; o usuário precisa confirmar o envio.
