// Executar SOMENTE em uma instancia e banco sinteticos de homologacao.
const { chromium } = require(process.env.PLAYWRIGHT_MODULE || 'playwright');
const assert = require('node:assert/strict');
const fs = require('node:fs/promises');
const path = require('node:path');
const base = process.env.HEMOCHAIN_URL || 'http://localhost:18089';
const output = path.resolve('target/aed-ui');

async function principal() {
    const browser = await chromium.launch({channel: process.env.PLAYWRIGHT_CHANNEL || 'msedge', headless: true});
    const context = await browser.newContext({viewport:{width:1440,height:1000}});
    const request = context.request;
    const erros = [];
    const stamp = Date.now();
    async function api(url, dados, perfil = 'GESTOR_HEMOCENTRO', hospitalId) {
        const headers = {'X-Perfil':perfil};
        if (hospitalId) headers['X-Hospital-Id'] = String(hospitalId);
        const r = dados === undefined ? await request.get(base+url,{headers}) : await request.post(base+url,{headers,data:dados});
        assert(r.ok(), `${url}: ${r.status()} ${await r.text()}`);
        return r.json();
    }
    function dia(offset) {
        const d = new Date(); d.setUTCDate(d.getUTCDate()+offset);
        return d.toISOString().slice(0,10);
    }
    try {
        await fs.mkdir(output,{recursive:true});
        const usuario = await api('/usuarios/register',{nome:'Gestor sintetico AED',email:`aed.${stamp}@example.test`,senha:'AedSintetico-2026',perfil:'GESTOR_HEMOCENTRO'});
        const pedidos=[];
        for (let i=0;i<3;i++) {
            const h=await api('/hospitais',{nome:`Hospital sintetico AED ${stamp}-${i}`,cnpj:'SINTETICO',telefone:'0000'});
            pedidos.push(await api('/requisicoes',{hospitalId:h.id,tipoComponente:'CONCENTRADO_HEMACIAS',tipoSanguineo:'A_NEGATIVO',quantidade:1,urgencia:'ROTINA',prazoLimite:dia(1)},'HOSPITAL_SOLICITANTE',h.id));
        }
        // Duas validades iguais exercitam o desempate por ID; a primeira e posterior.
        const bolsas=[];
        for (const [i,coleta] of [0,-30,-30].entries()) {
            bolsas.push(await api('/bolsas',{codigo:`AED-UI-${stamp}-${i}`,tipoComponente:'CONCENTRADO_HEMACIAS',tipoSanguineo:'O_NEGATIVO',volumeMl:450,dataColeta:dia(coleta)}));
        }
        await context.addInitScript(u=>localStorage.setItem('hemochainUsuario',JSON.stringify(u)),usuario);
        const page=await context.newPage();
        page.on('pageerror',e=>erros.push(e.message));
        await page.goto(base+'/atendimento.html');
        await page.locator(`#aed-pedidos tr[data-pedido-id="${pedidos[0].id}"]`).waitFor();
        const coords=[[1,0],[3,0],[0,2]];
        for (let i=0;i<3;i++) {
            const linha=page.locator(`#aed-pedidos tr[data-pedido-id="${pedidos[i].id}"]`);
            await linha.locator('input[type=checkbox]').check();
            await linha.locator('[data-eixo=x]').fill(String(coords[i][0]));
            await linha.locator('[data-eixo=y]').fill(String(coords[i][1]));
        }
        const antes=await api('/bolsas');
        const resposta=page.waitForResponse(r=>r.url().endsWith('/aed/demonstrar')&&r.request().method()==='POST');
        await page.locator('#aed-executar').click();
        const http=await resposta; assert.equal(http.status(),200);
        const resultado=await http.json();
        assert.equal(resultado.escopo,'TEMPORARIA_SEM_GRAVACAO');
        assert.deepEqual(resultado.atendimentos.flatMap(a=>a.bolsas.map(b=>b.id)),[bolsas[1].id,bolsas[2].id,bolsas[0].id]);
        assert.deepEqual(resultado.rota.pontos.map(p=>p.hospitalId),[0,...pedidos.map(p=>p.hospital.id)]);
        assert(Math.abs(resultado.rota.distanciaTotal-(3+Math.sqrt(13)))<1e-9);
        await page.locator('#aed-mensagem').filter({hasText:'Demonstração concluída'}).waitFor();
        assert.match(await page.locator('#aed-resultado').innerText(),/hash na posição/);
        assert.match(await page.locator('#aed-resultado').innerText(),/6\.605551/);
        assert.deepEqual(await api('/bolsas'),antes);
        await page.locator('#painelAed').screenshot({path:path.join(output,'painel-desktop.png')});
        await page.setViewportSize({width:390,height:844});
        await page.locator('#painelAed').screenshot({path:path.join(output,'painel-mobile.png')});
        const largura=await page.evaluate(()=>({pagina:document.documentElement.scrollWidth,tela:innerWidth}));
        assert(largura.pagina<=largura.tela+1,'Painel nao pode alargar a pagina no celular.');
        const novamente=await api('/aed/demonstrar',{pedidos:resultado.atendimentos.map(a=>{
            const i=pedidos.findIndex(p=>p.id===a.pedidoId); return {requisicaoId:a.pedidoId,x:coords[i][0],y:coords[i][1]};
        })});
        assert.deepEqual(novamente,resultado);
        assert.deepEqual(erros,[]);
        await fs.writeFile(path.join(output,'resultado.json'),JSON.stringify({data:new Date().toISOString(),base,status:'APROVADO',resultado,errosJavaScript:erros,largura},null,2));
        console.log(JSON.stringify({status:'APROVADO',alocacoes:resultado.atendimentos.map(a=>[a.pedidoId,a.bolsas[0].id]),distancia:resultado.rota.distanciaTotal,errosJavaScript:erros,largura},null,2));
    } finally { await browser.close(); }
}
principal().catch(erro=>{console.error(erro);process.exitCode=1;});
