<a id="readme-top"></a>

<!-- PROJECT SHIELDS -->
[![Contributors][contributors-shield]][contributors-url]
[![Forks][forks-shield]][forks-url]
[![Stargazers][stars-shield]][stars-url]
[![Issues][issues-shield]][issues-url]
[![License][license-shield]][license-url]
[![LinkedIn][linkedin-shield]][linkedin-url]

<!-- PROJECT LOGO -->
<br />
<div align="center">
  <!-- Opcional: adicione uma logo em docs/images/logo.png e descomente abaixo
  <a href="https://github.com/AnotherOne07/compilador_quinas">
    <img src="docs/images/logo.png" alt="Logo Quinas" width="80" height="80">
  </a>
  -->

  <h3 align="center">Compilador Quinas</h3>

  <p align="center">
    Compilador completo (front-end e geração de código alvo em Haskell) para a linguagem funcional estaticamente tipada <strong>Quinas</strong>, desenvolvido em Java com SableCC.
    <br />
    <a href="#sobre-o-projeto"><strong>Explorar a documentação »</strong></a>
    <br />
    <br />
    <a href="#como-usar">Ver Exemplos</a>
    &middot;
    <a href="https://github.com/AnotherOne07/compilador_quinas/issues/new?labels=bug">Reportar Bug</a>
    &middot;
    <a href="https://github.com/AnotherOne07/compilador_quinas/issues/new?labels=enhancement">Sugerir Melhoria</a>
  </p>
</div>

<!-- TABLE OF CONTENTS -->
<details>
  <summary>Sumário</summary>
  <ol>
    <li>
      <a href="#sobre-o-projeto">Sobre o Projeto</a>
      <ul>
        <li><a href="#arquitetura-do-compilador">Arquitetura do Compilador</a></li>
        <li><a href="#recursos-da-linguagem-quinas">Recursos da Linguagem Quinas</a></li>
        <li><a href="#tecnologias-utilizadas">Tecnologias Utilizadas</a></li>
      </ul>
    </li>
    <li>
      <a href="#começando">Começando</a>
      <ul>
        <li><a href="#pré-requisitos">Pré-requisitos</a></li>
        <li><a href="#instalação-e-compilação">Instalação e Compilação</a></li>
      </ul>
    </li>
    <li>
      <a href="#como-usar">Como Usar</a>
      <ul>
        <li><a href="#exemplo-de-entrada-e-saída">Exemplo de Entrada e Saída</a></li>
        <li><a href="#suíte-de-testes">Suíte de Testes</a></li>
      </ul>
    </li>
    <li><a href="#estrutura-do-projeto">Estrutura do Projeto</a></li>
    <li><a href="#roadmap">Roadmap</a></li>
    <li><a href="#contribuindo">Contribuindo</a></li>
    <li><a href="#licença">Licença</a></li>
    <li><a href="#contato">Contato</a></li>
    <li><a href="#agradecimentos">Agradecimentos</a></li>
  </ol>
</details>

<!-- ABOUT THE PROJECT -->
## Sobre o Projeto

<!-- Opcional: adicione um print da AST gráfica ou da execução no terminal em docs/images/screenshot.png
[![Compilador Quinas Screenshot][product-screenshot]](https://github.com/AnotherOne07/compilador_quinas)
-->

O **Compilador Quinas** implementa todas as etapas clássicas de compilação para a linguagem **Quinas** — uma linguagem funcional, expressiva e estaticamente tipada — traduzindo programas `.qui` diretamente para código **Haskell** executável (`.hs`).

O projeto demonstra na prática conceitos fundamentais de engenharia de compiladores:
* **Definição formal de linguagem:** especificação léxica, gramática livre de contexto e regras de transformação para Árvore Sintática Abstrata (AST) em [SableCC](src/grupo_6.sable).
* **Análise semântica rigorosa:** tabela de símbolos com pilha de escopos aninhados, verificação estática de tipos, suporte a funções de alta ordem, ocultamento (*shadowing*) e detecção de erros com linha e coluna.
* **Geração de código alvo:** transpilação da AST validada para código Haskell funcional e legível, pronto para execução via GHC.
* **Visualização da AST:** exportação textual hierárquica (`arvore_ast.txt`) e visualizador interativo em interface gráfica Java Swing.

### Arquitetura do Compilador

```mermaid
flowchart LR
    A["Código Fonte (.qui)"] --> B["Lexer & Parser\n(SableCC)"]
    B --> C["AST\n(arvore_ast.txt + Swing)"]
    C --> D["Analisador Semântico\n(Tabela de Símbolos e Tipos)"]
    D --> E["Gerador de Código\n(GeradorHaskell)"]
    E --> F["Código Alvo (.hs)\n(Executável via GHC)"]
```

### Recursos da Linguagem Quinas

* **Tipos estáticos:** `numero` (inteiros decimais, binários `0b...` e reais com vírgula `2,5`, com promoção implícita de inteiro para real) e `booleano` (`V` e `F`).
* **Ponto de entrada único:** marcado explicitamente pelo prefixo `++`.
* **Funções de alta ordem e recursão:** passagem de funções como argumentos, assinaturas de função como parâmetros e resolução em duas passadas (permite chamar funções declaradas posteriormente no arquivo).
* **Escopos aninhados e constantes locais:** blocos com constantes imutáveis (`[ tipo CONST [valor] ]`), suporte a *shadowing* com restauração ao encerrar o escopo e proteção contra autorreferência.
* **Expressões com guardas:** estruturas condicionais funcionais com casos `|| condicao = resultado` e caso padrão obrigatório `|| # = resultado`.
* **Operadores:** aritméticos (`+`, `-`, `.`, `/`, `//`, `\`, `´`), relacionais (`>>`, `<<`, `==`), lógicos (`v`, `^`, `¬`) e agrupamento `< ... >`.
* **Biblioteca padrão embutida:** funções matemáticas predefinidas `Seno`, `Cosseno`, `Tangente` e `Logaritmo`.

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

### Tecnologias Utilizadas

* [![Java][Java-badge]][Java-url]
* [![SableCC][SableCC-badge]][SableCC-url]
* [![Haskell][Haskell-badge]][Haskell-url]
* [![Eclipse][Eclipse-badge]][Eclipse-url]

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

<!-- GETTING STARTED -->
## Começando

Siga os passos abaixo para obter uma cópia local do projeto, compilar e executar programas em Quinas.

### Pré-requisitos

* **JDK 14 ou superior** (recomendado JDK 17+)
  ```sh
  java -version
  javac -version
  ```
* **GHC / `runghc`** *(opcional — necessário apenas para executar o código Haskell gerado)*
  ```sh
  ghc --version
  ```
* **Eclipse IDE for Java Developers** *(opcional — caso prefira importar o projeto diretamente)*

### Instalação e Compilação

1. Clone o repositório:
   ```sh
   git clone https://github.com/AnotherOne07/compilador_quinas.git
   cd compilador_quinas
   ```

2. Compile os arquivos Java:

   **Linux / macOS:**
   ```sh
   mkdir -p bin
   find src -name "*.java" > sources.txt
   javac -encoding UTF-8 -d bin @sources.txt
   ```

   **Windows (PowerShell):**
   ```powershell
   New-Item -ItemType Directory -Force -Path bin | Out-Null
   (Get-ChildItem -Recurse -Filter *.java src).FullName | Set-Content sources.txt
   javac -encoding UTF-8 -d bin "@sources.txt"
   ```

   *(Alternativamente, importe a pasta do projeto no **Eclipse** via `File > Import > Existing Projects into Workspace`.)*

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

<!-- USAGE EXAMPLES -->
## Como Usar

Execute a classe principal `quina.Main` passando opcionalmente o arquivo `.qui` de entrada e o caminho do arquivo `.hs` de saída (os padrões são `expressao.qui` e `saida.hs`):

```sh
java --module-path bin -m Quinas/quina.Main expressao.qui saida.hs
```

Durante a execução, o compilador:
1. Gera a AST em texto no arquivo `arvore_ast.txt`.
2. Executa a análise semântica e exibe as tabelas de símbolos no console.
3. Gera o código Haskell correspondente em `saida.hs`.
4. Abre a janela gráfica (Swing) com a visualização interativa da AST.

Para executar o código Haskell gerado:
```sh
runghc saida.hs
```

### Exemplo de Entrada e Saída

**Entrada (`expressao.qui`):**
```text
-- Escopos aninhados, ocultamento temporário de constante e restauração após pop()

[ numero TesteOcultamento [numero base] :
 [
    [
        [ numero FATOR [10] ]
        [
            [ booleano FATOR [V] ] -- oculta FATOR (numero) do bloco externo
            [
                || FATOR = 5
                || # = 0
            ]
        ] + FATOR + base -- bloco interno encerrado: FATOR volta a ser numero
    ]
 ]
]

++ [ numero Principal [] :
 [
    TesteOcultamento[2,5]
 ]
]
```

**Saída gerada (`saida.hs` — trecho principal):**
```haskell
fn_TesteOcultamento :: Double -> Double
fn_TesteOcultamento var_base = (let const_FATOR = (10.0 :: Double) in (((let const_FATOR = (True :: Bool) in (if const_FATOR then 5.0 else 0.0)) + const_FATOR) + var_base))

fn_Principal :: Double
fn_Principal = (fn_TesteOcultamento (2.5))

main :: IO ()
main = print fn_Principal
```

**Resultado da execução com `runghc saida.hs`:**
```text
17.5
```

### Suíte de Testes

O diretório [`testes/`](testes) contém casos de validação cobrindo cenários de sucesso e erros semânticos:

| Categoria | Diretório | Casos cobertos |
| :--- | :--- | :--- |
| **Sucesso** | `testes/sucesso/` | Recursão e coerção de tipos, escopos aninhados e *shadowing*, polimorfismo e funções de alta ordem |
| **Falha** | `testes/falha/` | Ausência ou duplicidade de `++`, identificadores não declarados, acesso fora de escopo, redeclaração, autorreferência em constante, tipos incompatíveis em operações/retornos e erros em alta ordem |

Exemplo executando um caso de teste específico:
```sh
java --module-path bin -m Quinas/quina.Main testes/sucesso/03_polimorfismo_alta_ordem.qui saida.hs
```

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

<!-- PROJECT STRUCTURE -->
## Estrutura do Projeto

```text
compilador_quinas/
├── src/
│   ├── grupo_6.sable                  # Especificação léxica, sintática e AST (SableCC)
│   ├── module-info.java               # Definição do módulo Java (java.desktop)
│   ├── quina/
│   │   ├── Main.java                  # Ponto de entrada e orquestração das fases
│   │   ├── ASTDisplay.java            # Visualizador gráfico da AST em Java Swing
│   │   ├── semantico/                 # Analisador semântico, tabela de símbolos e tipos
│   │   └── gerador/                   # Gerador de código alvo em Haskell
│   └── quinas/                        # Lexer, Parser e nós da AST gerados pelo SableCC
├── testes/
│   ├── sucesso/                       # Programas válidos em Quinas (.qui)
│   └── falha/                         # Programas com erros semânticos intencionais (.qui)
├── expressao.qui                      # Exemplo padrão de entrada
├── arvore_ast.txt                     # Saída textual da AST
└── saida.hs                           # Código Haskell gerado
```

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

<!-- ROADMAP -->
## Roadmap

- [x] Análise Léxica e Sintática com SableCC (`grupo_6.sable`)
- [x] Construção e visualização gráfica/textual da AST
- [x] Análise Semântica (tabela de símbolos, escopos, checagem de tipos e alta ordem)
- [x] Geração de código alvo em Haskell (`GeradorHaskell`)
- [x] Suíte de testes de sucesso e falha semântica
- [ ] Automatização de testes com JUnit e pipeline de CI (GitHub Actions)
- [ ] Empacotamento com Maven/Gradle e geração de `.jar` executável

Veja as [issues abertas](https://github.com/AnotherOne07/compilador_quinas/issues) para a lista completa de melhorias propostas e problemas conhecidos.

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

<!-- CONTRIBUTING -->
## Contribuindo

Contribuições são muito bem-vindas! Se você tiver sugestões para melhorar o compilador, faça um fork do repositório e abra um Pull Request, ou crie uma issue com a tag `enhancement`.

1. Faça um Fork do projeto
2. Crie sua Branch de feature (`git checkout -b feature/MinhaMelhoria`)
3. Faça o Commit das suas alterações (`git commit -m 'feat: adiciona MinhaMelhoria'`)
4. Faça o Push para a Branch (`git push origin feature/MinhaMelhoria`)
5. Abra um Pull Request

### Contribuidores

<a href="https://github.com/AnotherOne07/compilador_quinas/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=AnotherOne07/compilador_quinas" alt="Contribuidores do projeto" />
</a>

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

<!-- LICENSE -->
## Licença

Distribuído sob a licença **MIT**. Veja o arquivo [LICENSE](LICENSE) para mais informações.

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

<!-- CONTACT -->
## Contato

**Francisco Almir dos Santos Junior** - [LinkedIn](https://www.linkedin.com/in/francisco-almir-dos-santos-junior-94843022a/) - francisco.prosts@gmail.com

Link do Projeto: [https://github.com/AnotherOne07/compilador_quinas](https://github.com/AnotherOne07/compilador_quinas)

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

<!-- ACKNOWLEDGMENTS -->
## Agradecimentos

* [SableCC](https://sablecc.org/) — gerador de analisadores léxicos e sintáticos em Java
* [Glasgow Haskell Compiler (GHC)](https://www.haskell.org/ghc/) — compilador alvo para execução dos programas gerados
* [Best-README-Template](https://github.com/othneildrew/Best-README-Template) — modelo base utilizado nesta documentação
* [Img Shields](https://shields.io) — badges utilizados no cabeçalho e tecnologias

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

<!-- MARKDOWN LINKS & IMAGES -->
[contributors-shield]: https://img.shields.io/github/contributors/AnotherOne07/compilador_quinas.svg?style=for-the-badge
[contributors-url]: https://github.com/AnotherOne07/compilador_quinas/graphs/contributors
[forks-shield]: https://img.shields.io/github/forks/AnotherOne07/compilador_quinas.svg?style=for-the-badge
[forks-url]: https://github.com/AnotherOne07/compilador_quinas/network/members
[stars-shield]: https://img.shields.io/github/stars/AnotherOne07/compilador_quinas.svg?style=for-the-badge
[stars-url]: https://github.com/AnotherOne07/compilador_quinas/stargazers
[issues-shield]: https://img.shields.io/github/issues/AnotherOne07/compilador_quinas.svg?style=for-the-badge
[issues-url]: https://github.com/AnotherOne07/compilador_quinas/issues
[license-shield]: https://img.shields.io/github/license/AnotherOne07/compilador_quinas.svg?style=for-the-badge
[license-url]: https://github.com/AnotherOne07/compilador_quinas/blob/master/LICENSE
[linkedin-shield]: https://img.shields.io/badge/-LinkedIn-black.svg?style=for-the-badge&logo=linkedin&colorB=555
[linkedin-url]: https://www.linkedin.com/in/francisco-almir-dos-santos-junior-94843022a/
[product-screenshot]: docs/images/screenshot.png

[Java-badge]: https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white
[Java-url]: https://www.oracle.com/java/
[SableCC-badge]: https://img.shields.io/badge/SableCC-3.x-2E7D32?style=for-the-badge
[SableCC-url]: https://sablecc.org/
[Haskell-badge]: https://img.shields.io/badge/Haskell-5D4F85?style=for-the-badge&logo=haskell&logoColor=white
[Haskell-url]: https://www.haskell.org/
[Eclipse-badge]: https://img.shields.io/badge/Eclipse-2C2255?style=for-the-badge&logo=eclipseide&logoColor=white
[Eclipse-url]: https://www.eclipse.org/
