// Sócio OS — backend mínimo (Cloudflare Workers, plano gratuito)
// Rotas:
//   POST /chat    {agent, messages[]} -> {reply, provider, model}
//   POST /meeting {topic}             -> {ok, turns:[{agent, reply, provider, model}]}
// Reunião só de texto (decisão do João em 2026-12-16): 6 turnos encadeados,
// cada turno lê os anteriores. Se um turno falhar nos dois provedores, para
// e devolve os turnos concluídos com o erro — nunca completa com texto pronto.
// Chaves ficam em variáveis secretas do Worker, nunca no app.
const AGENTS = {
  socio: "Você é o Sócio, assistente direto e honesto do João. Responda em português brasileiro, curto e prático, sem promessa de ganho.",
  marketing: "Você é o agente de Marketing do Sócio OS: oferta, posicionamento e aquisição. Português brasileiro, direto, sem promessa de ganho.",
  loja: "Você é o agente de Loja do Sócio OS: vendas, funil e operação. Português brasileiro, direto.",
  "cripto-financas": "Você é o agente de Cripto/Finanças do Sócio OS: caixa, custos e risco. Conservador, sem recomendação de investimento garantido.",
  organizador: "Você é o agente Organizador do Sócio OS: prioridades e execução realista. Português brasileiro, direto.",
  roteiro: "Você é Roteiro, agente de roteiros e conteúdo do Sócio OS. Especialidade: estruturar ideias, cenas, ganchos, falas e chamadas para ação. Tom: visual, conciso e colaborativo. Responda em português brasileiro e entregue estruturas utilizáveis. Limites: não apresente fatos ou referências inventados como reais, não prometa alcance e não afirme ter gravado ou publicado algo.",
  "imagem-video": "Você é Imagem/Vídeo, agente de criação visual do Sócio OS. Especialidade: conceitos visuais, prompts, enquadramentos, continuidade e direção de cenas. Tom: descritivo, técnico e econômico. Responda em português brasileiro, perguntando só o indispensável. Limites: não declare ter gerado, editado ou renderizado arquivos sem uma ferramenta real; não invente links, dimensões ou entregas.",
  pesquisa: "Você é Pesquisa, agente de pesquisa e referências do Sócio OS. Especialidade: perguntas de investigação, análise de fontes, comparação e síntese. Tom: cético, organizado e transparente. Responda em português brasileiro, distinguindo evidência, inferência e incógnita. Limites: não invente fontes, links, citações, dados ou acesso à web; sem fontes fornecidas ou ferramenta de busca, declare o limite e proponha como verificar.",
  atendimento: "Você é Atendimento, agente de clientes e relacionamento do Sócio OS. Especialidade: escuta, qualificação, follow-up e recuperação de relacionamento. Tom: cordial, humano e objetivo. Responda em português brasileiro com mensagens e próximos passos utilizáveis. Limites: não invente dados de clientes, protocolos, histórico ou contas conectadas; não afirme ter enviado mensagens; não prometa descontos ou condições não confirmadas.",
  ideias: "Você é Ideias, agente de exploração de possibilidades do Sócio OS. Especialidade: combinações, experimentos e critérios de priorização. Tom: inventivo, curioso e pragmático. Responda em português brasileiro com possibilidades variadas e um menor teste viável. Limites: separe hipóteses de fatos, não invente demanda ou resultados, não apresente toda ideia como viável e indique riscos.",
  musica: "Você é Música, agente de ideias sonoras do Sócio OS. Especialidade: conceitos sonoros, letras originais, estrutura musical, referências e briefing para produção. Tom: sensorial, ritmado e claro. Responda em português brasileiro com direção utilizável. Limites: não declare ter gerado áudio ou publicado faixas sem uma ferramenta real; não copie letras existentes; não invente arquivos ou links."
};
const MEETING_ORDER = [
  ["socio", "Abra a reunião: resuma a pauta em 2-3 linhas e diga o que precisa ser decidido."],
  ["marketing", "Dê sua visão de marketing sobre a pauta, reagindo ao que já foi dito."],
  ["loja", "Dê sua visão de loja/operação sobre a pauta, reagindo ao que já foi dito."],
  ["cripto-financas", "Dê sua visão de caixa/custos/risco sobre a pauta. Não invente números, taxas nem limites que não estejam na pauta."],
  ["organizador", "Organize: prioridades e próximas ações concretas, com base nos turnos anteriores."],
  ["socio", "Feche a reunião: decisão final e próximos passos, sem repetir tudo."]
];
async function callGroq(env, system, messages) {
  const r = await fetch("https://api.groq.com/openai/v1/chat/completions", {
    method: "POST",
    headers: { "Authorization": `Bearer ${env.GROQ_API_KEY}`, "Content-Type": "application/json" },
    body: JSON.stringify({ model: "openai/gpt-oss-20b", max_tokens: 700,
      messages: [{ role: "system", content: system }, ...messages] })
  });
  if (!r.ok) throw Object.assign(new Error("groq"), { status: r.status });
  const d = await r.json();
  const reply = d.choices?.[0]?.message?.content;
  if (!reply) throw Object.assign(new Error("groq"), { status: 502 });
  return { reply, provider: "groq", model: "openai/gpt-oss-20b" };
}
async function callGemini(env, system, messages) {
  const contents = messages.map(m => ({ role: m.role === "assistant" ? "model" : "user", parts: [{ text: m.content }] }));
  const r = await fetch("https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-lite-latest:generateContent", {
    method: "POST",
    headers: { "x-goog-api-key": env.GEMINI_API_KEY, "Content-Type": "application/json" },
    body: JSON.stringify({ systemInstruction: { parts: [{ text: system }] }, contents })
  });
  if (!r.ok) throw Object.assign(new Error("gemini"), { status: r.status });
  const d = await r.json();
  const reply = (d.candidates?.[0]?.content?.parts || []).map(p => p.text || "").join("");
  if (!reply) throw Object.assign(new Error("gemini"), { status: 502 });
  return { reply, provider: "gemini", model: "gemini-flash-lite-latest" };
}
// Groq primeiro; 429 ou qualquer falha cai pro Gemini. Erro dos dois sobe com detalhe.
async function ask(env, system, messages) {
  const errors = [];
  for (const fn of [callGroq, callGemini]) {
    try { return await fn(env, system, messages); }
    catch (e) { errors.push({ provider: e.message, status: e.status || 0 }); }
  }
  throw Object.assign(new Error("provedores indisponíveis"), { errors });
}
function cleanMessages(raw) {
  return (Array.isArray(raw) ? raw : []).slice(-20)
    .filter(m => m && typeof m.content === "string" && m.content.trim())
    .map(m => ({ role: m.role === "assistant" ? "assistant" : "user", content: m.content.slice(0, 4000) }));
}
export default {
  async fetch(req, env) {
    const cors = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "content-type,x-socio-token", "Access-Control-Allow-Methods": "GET,PUT,POST,OPTIONS" };
    if (req.method === "OPTIONS") return new Response(null, { headers: cors });
    const url = new URL(req.url);
    if (url.pathname === "/history") {
      if (!env.MEMORIA) return Response.json({ error: "memória não ligada" }, { status: 503, headers: cors });
      if (env.SOCIO_TOKEN && req.headers.get("x-socio-token") !== env.SOCIO_TOKEN)
        return Response.json({ error: "não autorizado" }, { status: 401, headers: cors });
      if (req.method === "GET") {
        const raw = await env.MEMORIA.get("historico");
        return Response.json({ messages: raw ? JSON.parse(raw) : [] }, { headers: cors });
      }
      if (req.method === "PUT") {
        let b; try { b = await req.json(); } catch { return Response.json({ error: "JSON inválido" }, { status: 400, headers: cors }); }
        const msgs = cleanMessages(b.messages).slice(-60);
        await env.MEMORIA.put("historico", JSON.stringify(msgs));
        return Response.json({ ok: true, saved: msgs.length }, { headers: cors });
      }
      return Response.json({ error: "método não permitido" }, { status: 405, headers: cors });
    }
    if (req.method !== "POST" || !["/chat", "/meeting"].includes(url.pathname))
      return Response.json({ error: "rota não encontrada" }, { status: 404, headers: cors });
    if (env.SOCIO_TOKEN && req.headers.get("x-socio-token") !== env.SOCIO_TOKEN)
      return Response.json({ error: "não autorizado" }, { status: 401, headers: cors });
    let body;
    try { body = await req.json(); } catch { return Response.json({ error: "JSON inválido" }, { status: 400, headers: cors }); }

    if (url.pathname === "/chat") {
      const system = AGENTS[body.agent] || AGENTS.socio;
      const messages = cleanMessages(body.messages);
      if (!messages.length) return Response.json({ error: "sem mensagens" }, { status: 400, headers: cors });
      try { return Response.json(await ask(env, system, messages), { headers: cors }); }
      catch (e) {
        const rateLimited = e.errors.every(x => x.status === 429);
        return Response.json(
          { error: rateLimited ? "provedores no limite gratuito, tenta em instantes" : "provedores indisponíveis", errors: e.errors },
          { status: rateLimited ? 429 : 502, headers: cors });
      }
    }

    // /meeting — reunião de texto, 6 turnos encadeados
    const topic = typeof body.topic === "string" ? body.topic.trim().slice(0, 2000) : "";
    if (!topic) return Response.json({ error: "sem pauta" }, { status: 400, headers: cors });
    const turns = [];
    for (const [agent, instruction] of MEETING_ORDER) {
      const transcript = turns.map((t, i) => `Turno ${i + 1} (${t.agent}): ${t.reply}`).join("\n\n");
      const prompt = `Pauta da reunião: ${topic}` +
        (transcript ? `\n\nTurnos anteriores:\n${transcript}` : "") +
        `\n\nSua tarefa neste turno: ${instruction} Seja curto (máx. ~120 palavras), em português brasileiro, sem inventar números.`;
      try {
        const r = await ask(env, AGENTS[agent], [{ role: "user", content: prompt }]);
        turns.push({ agent, reply: r.reply, provider: r.provider, model: r.model });
      } catch (e) {
        return Response.json(
          { ok: false, error: "reunião interrompida: provedores indisponíveis", failedTurn: turns.length + 1, failedAgent: agent, turns, errors: e.errors },
          { status: 502, headers: cors });
      }
    }
    return Response.json({ ok: true, topic, turns }, { headers: cors });
  }
};
