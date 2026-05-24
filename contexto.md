# Projeto: Minecraft Cloud Save Mod (Google Drive / OneDrive)

Este documento centraliza a especificação técnica, o roteiro de desenvolvimento completo (roadmap) e o arquivo de contexto estruturado para Inteligência Artificial para o desenvolvimento de um mod de Minecraft focado em sincronização de mundos via nuvem.

---

## 1. Visão Geral do Produto
O objetivo deste projeto é desenvolver um mod para Minecraft focado em sincronização de mundos via nuvem (Cloud Save) utilizando a infraestrutura do próprio usuário (Google Drive ou OneDrive). O sistema elimina a necessidade de um servidor backend próprio, garantindo privacidade, escalabilidade e custo zero de hospedagem.

### Principais Casos de Uso
- O jogador fecha o mundo no Computador A; o mod compacta e envia o save para a nuvem.
- O jogador abre o Minecraft no Computador B usando a mesma conta; o mod baixa o mundo mais recente da nuvem e substitui o local de forma transparente.

---

## 2. Roteiro de Desenvolvimento (Roadmap Completo)

### Fase 1: Setup do Ambiente e Credenciais de Desenvolvedor
- [ ] *Criar um Projeto no Google Cloud Console:* Aceder ao console de desenvolvedor do Google e criar um projeto novo para o mod.
- [ ] *Ativar a Google Drive API:* Na biblioteca de APIs do projeto, ativar o acesso à API do Drive.
- [ ] *Configurar a Tela de Consentimento OAuth (OAuth Consent Screen):* - Definir o escopo de acesso restrito https://www.googleapis.com/auth/drive.appdata. Isto dá acesso apenas a uma pasta oculta exclusiva do seu mod (App Folder), impedindo que o mod veja ficheiros pessoais do utilizador.
- [ ] *Criar Credenciais OAuth 2.0:* Gerar um ID de cliente para *Aplicativos de Desktop* e descarregar o ficheiro de credenciais credentials.json.

### Fase 2: Arquitetura Multi-Versão e Configuração do Projeto
- [ ] *Configurar Submódulos no Gradle:* Dividir o projeto em módulos para separar a lógica de negócios da lógica do jogo:
    - core / common: Contém o código puro em Java que faz login no Google Drive, compacta ficheiros e gere o manifesto. Este código não depende de nenhuma classe interna do Minecraft.
    - fabric-1.20, fabric-1.21 (etc.): Contém apenas os Mixins e ganchos visuais específicos de cada versão do jogo.
- [ ] *Configurar as Dependências do Google no Core:* No build.gradle do módulo comum, adicionar as bibliotecas oficiais:
    groovy
    implementation 'com.google.api-client:google-api-client:2.0.0'
    implementation 'com.google.oauth-client:google-oauth-client-jetty:1.34.1'
    implementation 'com.google.apis:google-api-services-drive:v3-rev20220815-2.0.0'
    

### Fase 3: Integração da API e Fluxo de Autenticação
- [ ] *Fluxo de Autenticação Local:* Criar a classe que gere o login usando o LocalServerReceiver do Google. Ele abrirá o navegador do jogador automaticamente para consentimento, receberá o token de volta e guardará de forma criptografada na pasta de configurações local do mod (.minecraft/config/cloudsavemod/tokens/).

### Fase 4: Sistema de Ficheiros, Checksum e Manifesto Inteligente
- [ ] *Rotina de Compactação (ZIP):* Criar a lógica em Java que varre a pasta /saves/[mundo], gerando um ficheiro temporário mundo.zip.
- [ ] *Cálculo de Verificação (Checksum):* Gerar um hash SHA-256 do ficheiro .zip para comparar se o mundo sofreu alterações de facto antes de gastar internet a fazer uploads desnecessários.
- [ ] *Estruturar o Manifesto Inteligente (manifest.json):* Criar um ficheiro JSON leve que será enviado à nuvem junto com o mapa, contendo a estrutura de metadados de controlo.

### Fase 5: Integração com o Jogo (Ganchos e Mixins do Fabric)
- [ ] *Gancho de Inicialização (Menu de Mundos):* Utilizar um Mixin na tela SelectWorldScreen para disparar uma Thread assíncrona que lê o manifest.json no Google Drive.
    - Validação de Versão: Se o minecraft_version do manifesto for mais recente do que a versão atual do jogo, o mod deve bloquear o download automático e exibir um aviso de risco de Downgrade.
    - Se as versões forem compatíveis e o timestamp da nuvem for mais novo, descarrega o .zip e extrai na pasta /saves/.
- [ ] *Gancho de Saída (Fechamento do Mundo):* Utilizar um Mixin no método de encerramento do servidor integrado do singleplayer.
    - O mod inicia a compactação em background, atualiza os campos do manifest.json (incluindo a versão atual do jogo) e faz o upload dos ficheiros para o Drive.

### Fase 6: Interface Gráfica (UI) e Feedback
- [ ] *Tela de Login Inicial:* Adicionar um botão no menu principal do jogo ("Conectar Nuvem") caso o utilizador não esteja autenticado.
- [ ] *Telas de Alerta de Versão e Conflitos:* Desenvolver janelas de diálogo nativas (usando a API de telas do Fabric) para dar opções claras ao jogador em caso de conflitos de saves locais/nuvem ou incompatibilidade de versões.
- [ ] *Indicador de Sincronização:* Criar um pequeno overlay de texto ou ícone discreto de "Sincronizando..." na tela enquanto as Threads assíncronas trabalham em background.

---

## 3. Contexto do Projeto para Inteligência Artificial (Prompt Context)

Use o bloco abaixo para fornecer o contexto exato do projeto ao solicitar código ou soluções para uma IA.

```markdown
# Contexto do Projeto: Minecraft Cloud Save Mod

## Especificação Técnica & Stack
- *Tipo de Mod:* Client-Side (Roda puramente no cliente do usuário).
- *Plataforma de Modding:* Fabric API.
- *Linguagem:* Java (Compatibilidade Multi-Versão via submódulos Gradle).
- *Provedor de Nuvem:* Google Drive API v3 (Escopo restrito appdata / AppFolder oculta).
- *Mecanismo de Interceptação:* Mixins do Fabric.

## Estrutura de Arquivos na Nuvem (AppFolder)
1. [world_id].zip: Pasta /saves/[nome_do_mundo] compactada.
2. [world_id]_manifest.json: Ficheiro de metadados para tomada de decisões antes do download.

### Esquema do Arquivo de Manifesto (manifest.json)
{
  "world_id": "string-uuid-unico-do-mundo",
  "world_name": "Nome do Mundo Visível",
  "last_played": "ISO-8601-Timestamp",
  "minecraft_version": "1.21",
  "file_hash": "SHA-256-Checksum-Do-Zip"
}

## Fluxo de Regras de Negócio

### Fluxo A: Entrada no Menu do Jogo (SelectWorldScreen)
1. Verifica assincronamente o token local do Google Drive.
2. Lê o manifest.json da nuvem em background.
3. Se minecraft_version na nuvem for MAIOR que a do cliente atual, bloqueia o download automático e exibe aviso de Downgrade (prevenção de corrupção).
4. Se o timestamp da nuvem for mais recente e compatível, descarrega o .zip assincronamente e extrai em /saves/.

### Fluxo B: Saída do Mundo (Encerramento do Servidor Integrado)
1. O jogo encerra o salvamento local; o mod intercepta e inicia uma Thread secundária para gerar o .zip.
2. Calcula o hash SHA-256. Se for idêntico ao último manifesto da nuvem, aborta o upload (poupa banda).
3. Se modificado, faz o upload do .zip e cria/atualiza o manifest.json com o novo timestamp e a versão atual do cliente do Minecraft.

## Diretrizes para Geração de Código
- *Assincronismo:* Todas as operações de I/O de ficheiros e requisições HTTP para a API do Google Drive DEVEM utilizar CompletableFuture ou instâncias dedicadas de Thread. Nunca bloqueie a Main Thread do Minecraft (evitar congelamento de FPS).
- *Mixins Limpos:* Mantenha os Mixins injetando apenas o gatilho inicial. Toda a lógica pesada deve ser delegada para classes de serviço no módulo core/common.
- *Tratamento de Erros:* Em caso de falha de rede ou timeout da API, o save local deve permanecer intacto e o jogo não deve crashar.
