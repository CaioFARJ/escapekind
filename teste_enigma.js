// Verificacao exaustiva do enigma com a personagem acompanhante.
const fs = require('fs');
const nar = JSON.parse(fs.readFileSync('src/main/resources/static/narrative.json', 'utf-8'));
const idx = {};
for (const ch of nar.chapters) for (const sc of ch.scenes) idx[sc.id] = sc;
const puzzle = idx['puzzle_dossie'];
const comp = puzzle.companion;

const PTS = { DEFEND: 3, SUPPORT: 2, REPORT: 1, IGNORE: 0 };

// Replicas exatas da logica do engine.js
function disposition(intervencoes) {
  if (intervencoes >= comp.thresholds.willing) return 'WILLING';
  if (intervencoes >= comp.thresholds.hesitant) return 'HESITANT';
  return 'REFUSES';
}
function conversar(disposicao, sequencia) {
  let estado = 'IDLE';
  for (const abordagem of sequencia) {
    if (estado === 'GAVE' || estado === 'REFUSED') break;
    estado = comp.responses[disposicao][abordagem].outcome;
  }
  return estado;
}
function evaluatePuzzle(options, selectedIds) {
  const validos = options.filter(o => o.valid).map(o => o.id);
  const ev = selectedIds.filter(id => validos.includes(id));
  const ei = selectedIds.filter(id => !validos.includes(id));
  if (validos.length === 0) return 'NENHUMA';
  if (ev.length === 0) return 'NENHUMA';
  if (ev.length === validos.length && ei.length === 0) return 'FORTE';
  return 'FRACA';
}

const rotas = ['defend', 'support', 'report', 'ignore'];
const dialogos = [
  ['PRESSURE'],
  ['REASSURE'],
  ['TOGETHER'],
  ['PRESSURE', 'TOGETHER'],
  ['REASSURE', 'TOGETHER'],
];
let total = 0, falhas = 0;
const resumo = [];

for (const a of rotas) for (const b of rotas) {
  const pontos = PTS[a.toUpperCase()] + PTS[b.toUpperCase()];
  const intervencoes = (a !== 'ignore' ? 1 : 0) + (b !== 'ignore' ? 1 : 0);
  const disp = disposition(intervencoes);
  for (const dialogo of dialogos) {
    const estado = conversar(disp, dialogo);
    const deu = estado === 'GAVE';
    const opts = [
      ...idx[`c1_s2_${a}`].evidence,
      ...idx[`c2_s2_${b}`].evidence,
      ...puzzle.universalEvidence,
      ...(deu ? [comp.evidence] : []),
    ];
    const validos = opts.filter(o => o.valid).map(o => o.id);

    for (let m = 0; m < (1 << opts.length); m++) {
      const sel = opts.filter((_, i) => m & (1 << i)).map(o => o.id);
      const q = evaluatePuzzle(opts, sel);
      total++;

      const perfeito = validos.length > 0 && sel.length === validos.length
                       && validos.every(v => sel.includes(v));
      if (perfeito && q !== 'FORTE') { falhas++; console.log('FALHA perfeito', a, b, dialogo); }
      if (!perfeito && q === 'FORTE') { falhas++; console.log('FALHA falso FORTE', a, b, dialogo); }
      if (validos.length === 0 && q !== 'NENHUMA') { falhas++; console.log('FALHA sem validos', a, b); }
    }

    if (dialogo.length === 1) {
      resumo.push({
        rota: `${a}+${b}`,
        pontos,
        intervencoes,
        disp,
        abordagem: dialogo[0],
        estado,
        deu,
      });
    }
  }
}

console.log(`Combinacoes testadas: ${total}   Falhas: ${falhas}\n`);
console.log('percurso            pts  interv  disposicao  abordagem   resultado');
for (const r of resumo) {
  console.log(`${r.rota.padEnd(20)}${String(r.pontos).padEnd(5)}${String(r.intervencoes).padEnd(8)}${r.disp.padEnd(12)}${r.abordagem.padEnd(12)}${r.estado}`);
}

// Invariante pedagogica: quem ignorou nos dois capitulos nao obtem colaboracao
const passivos = resumo.filter(r => r.rota === 'ignore+ignore');
console.log('\nInvariante: percurso totalmente passivo nao obtem colaboracao ->',
            passivos.every(r => r.deu === false) ? 'VERIFICADA' : 'FALHOU');

const hesitantePressionado = resumo.find(r => r.disp === 'HESITANT' && r.abordagem === 'PRESSURE');
const hesitanteApoiado = resumo.find(r => r.disp === 'HESITANT' && r.abordagem === 'TOGETHER');
console.log('Invariante: pressionar uma Rita hesitante causa recusa ->',
            hesitantePressionado.estado === 'REFUSED' ? 'VERIFICADA' : 'FALHOU');
console.log('Invariante: oferecer apoio concreto permite colaboracao ->',
            hesitanteApoiado.estado === 'GAVE' ? 'VERIFICADA' : 'FALHOU');
