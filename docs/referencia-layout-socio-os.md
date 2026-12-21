# Sócio OS — adaptação da referência “dashboard de frota” para Android retrato

## 1. Leitura da referência (o que preservar)

A referência tem três zonas simultâneas:

1. **Esquerda — frota:** lista vertical de agentes, cada linha com avatar, nome, função e status.
2. **Centro — trabalho:** conversa com o agente selecionado, mídia dentro da conversa e campo de ordem na base.
3. **Direita — painel:** conta/modo, ações principais, tarefa atual e tarefas agendadas.

A identidade visual é: fundo quase preto azulado, painéis escuros com borda azul fina, texto claro, acento azul/ciano, status colorido pequeno, densidade de “centro de comando”, nada de cartões claros nem visual genérico de site.

**Regra de adaptação:** no celular retrato não se espremem as três colunas. Elas viram três camadas navegáveis, nesta ordem de importância:

- **Conversa/ordem = tela principal** (o centro da referência).
- **Agentes = trilho horizontal no topo + tela completa da frota** (a esquerda da referência).
- **Painel = faixa de status + bottom sheet / aba Painel** (a direita da referência).

Em paisagem ou largura ≥ 900px, o layout volta a ser literalmente as três colunas da referência.

---

## 2. Estrutura de telas

### 2.1 Comando (tela inicial, equivalente às 3 colunas)

De cima para baixo, em retrato:

1. **Top bar fixa (56px)**
   - Esquerda: núcleo mini animado (36px) + “SÓCIO OS”.
   - Direita: sino/alertas, nuvem discreta (céu real), avatar do João.
   - Fundo translúcido escuro com blur; borda inferior azul fina.

2. **Faixa de status (resumo do Painel direito)**
   - Linha compacta rolável horizontalmente com chips: `● Sistema online`, `Frota 3/10 ativas`, `Caixa R$ 585`, `Fundo 0%`, clima e BTC quando houver leitura.
   - Tocar num chip abre o Painel completo ou a tela correspondente. Nenhum chip é decorativo.

3. **Trilho de agentes (coluna esquerda adaptada)**
   - Título pequeno: “FROTA” + link “ver todos”.
   - Rolagem horizontal de cartões de agente de ~132×104px: avatar 44px, nome, função em 1 linha, status com ponto colorido (`Trabalhando`, `Pronto`, `Dormindo`, `Pausado`).
   - Agente selecionado: borda ciano forte + brilho; os demais, borda azul discreta.
   - Tocar seleciona o agente e troca a conversa abaixo sem sair da tela.

4. **Conversa com o agente selecionado (coluna central)**
   - Cabeçalho da conversa: avatar, nome, função, status e botão de voz.
   - Lista de mensagens: bolhas do João à direita (azul), do agente à esquerda (painel escuro), mídia (imagem/vídeo/áudio) como cartão dentro da bolha, horário pequeno.
   - Cartões especiais na conversa: ata de reunião, missão criada, resultado com botões (Ouvir, Copiar, Salvar).
   - Estado vazio: núcleo pequeno + “Nenhuma ordem ainda. Manda a primeira pro {agente}.” + 3 sugestões tocáveis.

5. **Composer fixo acima da navegação**
   - Campo “Ordem para o agente…” (cresce até 4 linhas), botão de microfone, botão enviar circular azul.
   - Acima do campo, ações rápidas em chips: `Reunião`, `Missão`, `Briefing`, `Scanner`.
   - Ao enviar: mensagem entra na conversa, status do agente vira “Trabalhando”, resposta local estruturada entra em seguida (sem fingir execução externa).

6. **Navegação inferior flutuante**
   - 5 destinos: **Comando, Dinheiro, Negócios, Frota, Painel**.
   - Ícones SVG próprios + rótulo; ativo em pílula azul. Altura 64px + área segura.

### 2.2 Frota (coluna esquerda em tela cheia)

- Busca no topo (“Buscar agente ou função”).
- Grade de 2 colunas com cartões maiores: avatar, nome, função, descrição curta, status, contador de missões.
- Filtros em chips: Todos, Trabalhando, Prontos, Dormindo.
- Tocar num agente: volta ao Comando com ele selecionado e a conversa aberta.
- Botão “Pausar frota” / “Religar frota” no topo, com confirmação visual (toast).
- Agente Imagem/Vídeo com selo “só quando precisa”.

### 2.3 Painel (coluna direita em tela cheia)

Seções empilhadas, na mesma ordem da referência:

1. **Conta e modo**
   - Linha de conta: avatar, nome, plano/estado (“Local no aparelho”).
   - Seletor de modo segmentado: `Normal | Economia | Apresentação`.
   - Apresentação oculta valores pessoais em todo o app.

2. **Ações principais**
   - Botão primário grande: **Ativar frota** (ou Pausar, conforme estado).
   - Botão secundário: **Configurar** (abre ajustes: reduzir movimento, tamanho da fonte, exportar/apagar dados, sobre/versão).

3. **Tarefa atual**
   - Cartão com título, agente responsável, progresso em barra, início e botão “abrir conversa”.

4. **Tarefas agendadas**
   - Lista com horário, título, recorrência e interruptor liga/desliga.
   - Exemplos reais: resumo do Gmail ~08:03, atualização de clima/cotações de manhã, capítulos seg/qua/sex 19h (marcado como posicionamento enquanto produção estiver pausada).

5. **Sistema**
   - Cérebros ligados (Groq, Gemini, OpenRouter) como status, sem prometer execução dentro do APK.
   - Versão do app, armazenamento local, exportar backup.

### 2.4 Dinheiro e Negócios (módulos do Sócio OS, mesmo esqueleto)

Mantêm top bar, faixa de status e navegação; o conteúdo usa os mesmos cartões:

- **Dinheiro:** caixa (número hero), lançamentos, fundo com barra e gráfico, pacotes de sites, calculadora de margem.
- **Negócios:** prospectos por etapa, gerador de mensagem, Shopee Afiliados, ClipVaulth Studio.
- Nessas telas, o trilho de agentes some; em troca entra um cabeçalho de seção com imagem/banner e título.

### 2.5 Céu (tela escondida)

Foto real de céu azul com poucas nuvens em tela cheia, fade lento, só botão translúcido “voltar”. Sem texto sobre a imagem.

---

## 3. Componentes (biblioteca mínima)

| Componente | Anatomia | Estados |
|---|---|---|
| `TopBar` | núcleo mini, título, ações | padrão, com alerta (ponto) |
| `StatusStrip` | chips roláveis de status | online, desatualizado (âmbar), offline |
| `AgentRail` / `AgentCard` | avatar, nome, função, status | selecionado, trabalhando, dormindo, pausado |
| `StatusPill` | ponto + texto | verde trabalhando, azul pronto, cinza dormindo, âmbar pausado |
| `ConversationHeader` | avatar, nome, função, voz | falando (anel aceso) |
| `MessageBubble` | texto, mídia opcional, horário, ações | João, agente, sistema |
| `MediaCard` | imagem/vídeo/áudio com legenda | carregando, erro com retry |
| `Composer` | ações rápidas, campo de ordem, microfone, enviar | vazio (enviar desabilitado), digitando, gravando |
| `PanelCard` | título de seção + linhas de estatística | padrão, alerta |
| `ModeSwitch` | segmentado 3 modos | normal, economia, apresentação |
| `TaskCard` | título, agente, progresso, horário | atual, agendada, concluída, atrasada |
| `BottomNav` | 5 destinos ícone+rótulo | ativo, com badge |
| `BottomSheet` | painel deslizante (configurar, detalhes) | aberto/fechado, arrastar p/ fechar |
| `Toast` | confirmação curta acima da nav | sucesso, aviso, erro |
| `Skeleton` | blocos pulsantes | carregando clima/cotações |
| `EmptyState` | núcleo pequeno, frase, ação | conversa vazia, lista vazia, gráfico vazio |

Regras: alvo de toque mínimo 48×48px; nenhum elemento com aparência de botão pode ser morto; emoji não é ícone de navegação (SVG inline próprio); verde/vermelho só com significado.

---

## 4. Tokens visuais

```css
:root{
  --bg0:#01040c; --bg1:#03122b;
  --surface:rgba(10,34,72,.72); --surface2:rgba(6,22,48,.92);
  --line:rgba(56,189,248,.32); --line-soft:rgba(56,189,248,.14);
  --blue300:#7dd3fc; --blue400:#38bdf8; --blue600:#0284c7;
  --text1:#eaf6ff; --text2:#a9cff2; --text3:#6e97bc;
  --ok:#34d399; --warn:#fbbf24; --danger:#f87171;
  --radius-card:20px; --radius-btn:14px;
  --nav-h:64px; --topbar-h:56px;
}
```

- Fundo: gradiente radial azul no topo + grade holográfica sutil (44px, ~5% de opacidade, máscara radial) + vinheta inferior.
- Cartões de vidro: superfície translúcida, borda luminosa, fio de luz no topo, sombra profunda.
- Tipografia system-ui (offline): display 30px/800 com letter-spacing; título de seção 13px/700 uppercase azul; corpo 15–16px/1.55; legenda 12px; números tabulares.
- Espaçamento em grade de 4px; margem lateral 14–16px; respiro interno de cartão 16–18px.

---

## 5. Layout responsivo

### Retrato (moto g24, ~360–412px CSS de largura)

```css
.app{display:flex;flex-direction:column;min-height:100dvh}
.topbar{position:sticky;top:0;height:var(--topbar-h);z-index:20}
.status-strip{display:flex;gap:8px;overflow-x:auto;padding:10px 14px;scrollbar-width:none}
.agent-rail{display:flex;gap:10px;overflow-x:auto;padding:4px 14px 12px;scroll-snap-type:x mandatory}
.agent-card{flex:0 0 132px;scroll-snap-align:start}
.conversation{flex:1;padding:0 14px}
.composer{position:sticky;bottom:calc(var(--nav-h) + 18px);padding:8px 14px}
.bottom-nav{position:fixed;left:10px;right:10px;bottom:10px;height:var(--nav-h)}
main{padding-bottom:calc(var(--nav-h) + 96px)} /* composer + nav nunca cobrem conteúdo */
```

### Paisagem / largura ≥ 900px (volta à referência)

```css
@media (min-width:900px){
  .app{display:grid;grid-template-columns:300px 1fr 320px;grid-template-rows:var(--topbar-h) 1fr}
  .topbar{grid-column:1/-1}
  .agent-rail{flex-direction:column;overflow-y:auto}   /* coluna esquerda */
  .conversation-wrap{border-inline:1px solid var(--line-soft)} /* centro */
  .panel-column{display:block;overflow-y:auto}          /* direita */
  .bottom-nav{display:none}
}
```

No retrato, `.panel-column` não existe como coluna: o mesmo conteúdo é renderizado na aba Painel e resumido na `StatusStrip`. Um único estado alimenta os dois.

---

## 6. Esqueleto HTML (arquivo único)

```html
<body>
  <div id="splash">…núcleo + nome + barra de inicialização…</div>
  <div id="ceu" hidden><button id="ceuVoltar">← voltar</button></div>

  <div class="app">
    <header class="topbar">
      <div class="brand"><span class="core-mini"></span><strong>SÓCIO OS</strong></div>
      <div class="top-actions">
        <button aria-label="Alertas">…svg…</button>
        <button aria-label="Céu" id="btnCeu">…svg nuvem…</button>
        <span class="avatar-user">J</span>
      </div>
    </header>

    <section class="status-strip" id="statusStrip" aria-label="Status do sistema"></section>

    <main id="telas">
      <section class="tela ativa" id="tela-comando">
        <div class="rail-head"><h2>Frota</h2><button data-ir="frota">Ver todos</button></div>
        <div class="agent-rail" id="agentRail" role="listbox" aria-label="Agentes"></div>

        <div class="conversation-wrap">
          <header class="conv-head" id="convHead"></header>
          <div class="messages" id="messages" aria-live="polite"></div>
        </div>

        <div class="composer">
          <div class="quick-actions" id="quickActions"></div>
          <div class="composer-row">
            <button id="btnMic" aria-label="Ditar ordem">…svg…</button>
            <textarea id="ordem" rows="1" placeholder="Ordem para o agente…"></textarea>
            <button id="btnEnviar" aria-label="Enviar ordem">…svg…</button>
          </div>
        </div>
      </section>

      <section class="tela" id="tela-dinheiro">…</section>
      <section class="tela" id="tela-negocios">…</section>
      <section class="tela" id="tela-frota">…grade de agentes…</section>
      <section class="tela" id="tela-painel">…conta, modo, ações, tarefas…</section>
    </main>

    <aside class="panel-column" id="panelColumn" aria-label="Painel"></aside>

    <nav class="bottom-nav" aria-label="Navegação principal">
      <button data-ir="comando" class="ativo">…Comando</button>
      <button data-ir="dinheiro">…Dinheiro</button>
      <button data-ir="negocios">…Negócios</button>
      <button data-ir="frota">…Frota</button>
      <button data-ir="painel">…Painel</button>
    </nav>
  </div>

  <div id="sheet" hidden></div>
  <div id="toast" role="status"></div>
</body>
```

---

## 7. Estado e JavaScript

Um único objeto de estado, persistido em `localStorage` (chave versionada, ex. `socioOS.v2`), renderização por funções puras a partir do estado:

```js
const estado = {
  agenteSelecionado: 'marketing',
  agentes: [
    {id:'marketing', nome:'Marketing', funcao:'Vendas e divulgação', status:'trabalhando', missoes:0},
    {id:'roteiro', nome:'Roteiro', funcao:'Histórias e capítulos', status:'pronto', missoes:0},
    {id:'imagem-video', nome:'Imagem/Vídeo', funcao:'Só quando precisa', status:'dormindo', missoes:0},
    {id:'loja', nome:'Loja', funcao:'Produtos e ofertas', status:'pronto', missoes:0},
    {id:'financas', nome:'Cripto/Finanças', funcao:'Caixa e mercado', status:'pronto', missoes:0},
    {id:'pesquisa', nome:'Pesquisa', funcao:'Dados e comparações', status:'pronto', missoes:0},
    {id:'atendimento', nome:'Atendimento', funcao:'Mensagens e clientes', status:'pronto', missoes:0},
    {id:'ideias', nome:'Ideias', funcao:'Novos projetos', status:'pronto', missoes:0},
    {id:'musica', nome:'Música', funcao:'Playlists e clima', status:'dormindo', missoes:0},
    {id:'organizador', nome:'Organizador', funcao:'Agenda e rotina', status:'trabalhando', missoes:0},
  ],
  conversas: { /* agenteId -> [{de:'joao'|'agente'|'sistema', texto, midia?, hora}] */ },
  frotaPausada: false,
  modo: 'normal', // normal | economia | apresentacao
  tarefaAtual: null,
  agendadas: [
    {hora:'08:03', titulo:'Resumo do Gmail — loja e investimentos', ativa:true},
    {hora:'08:05', titulo:'Atualizar clima e cotações', ativa:true},
    {hora:'19:00', titulo:'Capítulo ClipVaulth (seg/qua/sex)', ativa:false},
  ],
  // + dinheiro, negocios, extras, liveCache…
};
```

Funções de renderização: `renderStatusStrip()`, `renderAgentRail()`, `renderConversa()`, `renderPainel()` (alimenta aba e coluna), `renderFrota()`, `toast(msg)`, `irPara(tela)`.

Fluxo da ordem:

1. Enviar → adiciona mensagem do João, limpa o campo, agente vira `trabalhando` no trilho e no cabeçalho.
2. Resposta local estruturada entra como mensagem do agente (com ações: Ouvir via TTS, Copiar, Criar missão). O texto deixa claro quando algo depende do Sócio no chat — o app não finge execução externa.
3. Agente volta a `pronto`; contador de missões incrementa; tudo persiste.

Voz: `speechSynthesis` pt-BR para ouvir respostas/atas, com destaque do turno falado e botão parar; microfone só se `SpeechRecognition` existir no WebView — senão o botão mostra aviso honesto e o teclado continua. Nunca botão morto.

Dados ao vivo: clima e BTC/ETH via API pública com fonte + horário; falha mostra última leitura salva com selo “desatualizado”. Offline: banner fino e tudo que é local continua funcionando.

---

## 8. Animações e acabamento

- Entrada de cartões: fade + subir 16px, escalonado 60ms, 450ms ease-out.
- Núcleo: anéis girando (7s/11s/22s, sentidos opostos) + pulso 2,6s; acelera levemente quando um agente está falando.
- Troca de aba: fade 200ms + rolagem suave ao topo; trilho de agentes com snap.
- Barras de progresso: 800ms; números contam até o novo valor em ~600ms.
- Toast sobe, fica 2,5s, some. Skeleton pulsante no briefing.
- `prefers-reduced-motion`: desliga rotações e escalonamentos.
- Contraste mínimo 4,5:1; foco visível; `aria-label` em todo botão só-ícone; textos curtos em pt-BR; valores `R$ 1.234,56`.

## 9. Critério de aceite

Abrir o app e reconhecer a referência em 2 segundos: frota visível com status, conversa no centro com campo de ordem, painel acessível com conta/modo/tarefas — sem parecer site espremido, sem botão morto, sem estado em branco, utilizável com uma mão no moto g24 em retrato e virando as três colunas em paisagem.
