// Painel academico isolado: usa as classes visuais existentes e nao registra entregas.
(() => {
    const usuarioAed = JSON.parse(localStorage.getItem('hemochainUsuario') || 'null');
    if (usuarioAed?.perfil !== 'GESTOR_HEMOCENTRO') return;
    const porId = id => document.getElementById(id);
    const painel = porId('painelAed');
    painel.hidden = false;

    function elemento(pai, tag, texto) {
        const no = document.createElement(tag);
        if (texto !== undefined) no.textContent = texto;
        pai.appendChild(no);
        return no;
    }
    async function consultar(url, dados) {
        const resposta = await fetch(url, {
            method: dados === undefined ? 'GET' : 'POST',
            headers: {'Content-Type': 'application/json', 'X-Perfil': usuarioAed.perfil},
            body: dados === undefined ? undefined : JSON.stringify(dados)
        });
        const corpo = await resposta.json().catch(() => ({}));
        if (!resposta.ok) throw new Error(corpo.message || 'Não foi possível executar a demonstração. Confira os dados.');
        return corpo;
    }
    async function atualizar() {
        const pedidos = await consultar('/requisicoes');
        const corpo = porId('aed-pedidos');
        corpo.replaceChildren();
        porId('aed-resultado').replaceChildren();
        const hospitais = [];
        for (const pedido of pedidos) {
            if (pedido.status !== 'SOLICITADA' || pedido.tipoComponente !== 'CONCENTRADO_HEMACIAS') continue;
            let posicao = hospitais.indexOf(pedido.hospital.id);
            if (posicao < 0) { posicao = hospitais.length; hospitais.push(pedido.hospital.id); }
            const exemplos = [[1, 0], [3, 0], [0, 2]];
            const coordenadas = exemplos[posicao] || [posicao + 1, 2];
            const linha = elemento(corpo, 'tr');
            linha.dataset.pedidoId = pedido.id;
            const caixa = elemento(elemento(linha, 'td'), 'input');
            caixa.type = 'checkbox';
            caixa.setAttribute('aria-label', `Selecionar pedido ${pedido.id}`);
            elemento(linha, 'td', `#${pedido.id} / ${pedido.hospital.nome} (#${pedido.hospital.id})`);
            elemento(linha, 'td', pedido.tipoSanguineo);
            elemento(linha, 'td', pedido.quantidade);
            for (const [i, eixo] of ['x', 'y'].entries()) {
                const campo = elemento(elemento(linha, 'td'), 'input');
                campo.type = 'number'; campo.step = 'any'; campo.min = '-1000000'; campo.max = '1000000';
                campo.value = coordenadas[i]; campo.required = true; campo.dataset.eixo = eixo;
                campo.setAttribute('aria-label', `${eixo.toUpperCase()} do pedido ${pedido.id}`);
            }
        }
        porId('aed-mensagem').textContent = corpo.children.length
            ? 'Selecione um pedido, ou vários para demonstrar a escolha sucessiva dos vizinhos.'
            : 'Nenhum pedido de hemácias SOLICITADA. Cadastre pedidos na tela Requisições.';
    }
    function exibir(resultado) {
        const destino = porId('aed-resultado');
        destino.replaceChildren();
        elemento(destino, 'p', `Data: ${resultado.dataReferencia}. Alocação nesta execução — sem gravação. Hash manual: ${resultado.capacidadeHash} posições.`);
        for (const atendimento of resultado.atendimentos) {
            elemento(destino, 'h3', `Pedido #${atendimento.pedidoId} / hospital #${atendimento.hospitalId}`);
            elemento(destino, 'p', `Receptor: ${atendimento.receptor}; quantidade: ${atendimento.quantidadeSolicitada}. Consultas ao hash: ${atendimento.consultasHash}; candidatas válidas e compatíveis: ${atendimento.candidatasCompativeis}. ${atendimento.motivo}`);
            const lista = elemento(destino, 'ul');
            for (const bolsa of atendimento.bolsas) {
                elemento(lista, 'li', `Bolsa #${bolsa.id} alocada — hash na posição ${bolsa.posicaoHash}; matriz: ${bolsa.doador} → ${atendimento.receptor}, compatível; validade ${bolsa.validade} (FEFO; empate por ID).`);
            }
        }
        elemento(destino, 'h3', 'Rota por vizinho mais próximo');
        elemento(destino, 'p', resultado.rota.pontos.map(p => p.hospitalId === 0 ? 'Origem (0, 0)' : `Hospital #${p.hospitalId} (${p.x}, ${p.y})`).join(' → '));
        elemento(destino, 'p', `Distância total: ${resultado.rota.distanciaTotal.toFixed(6)} unidades sintéticas. Rota aberta, sem retorno; heurística sem garantia de ótimo global.`);
    }
    porId('aed-atualizar').onclick = async () => {
        try { await atualizar(); } catch (erro) { porId('aed-mensagem').textContent = erro.message; }
    };
    porId('aed-form').onsubmit = async evento => {
        evento.preventDefault();
        const pedidos = [];
        for (const linha of porId('aed-pedidos').children) {
            if (!linha.querySelector('input[type=checkbox]').checked) continue;
            pedidos.push({requisicaoId: Number(linha.dataset.pedidoId),
                x: Number(linha.querySelector('[data-eixo=x]').value), y: Number(linha.querySelector('[data-eixo=y]').value)});
        }
        porId('aed-resultado').replaceChildren();
        if (!pedidos.length) { porId('aed-mensagem').textContent = 'Selecione pelo menos um pedido.'; return; }
        porId('aed-executar').disabled = true;
        porId('aed-mensagem').textContent = 'Executando os quatro algoritmos...';
        try {
            exibir(await consultar('/aed/demonstrar', {pedidos}));
            porId('aed-mensagem').textContent = 'Demonstração concluída. Nenhuma reserva ou entrega foi gravada.';
        } catch (erro) { porId('aed-mensagem').textContent = erro.message; }
        finally { porId('aed-executar').disabled = false; }
    };
    atualizar().catch(erro => { porId('aed-mensagem').textContent = erro.message; });
})();
