package quina;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.PushbackReader;
import java.nio.charset.StandardCharsets;

import quina.gerador.GeradorHaskell;
import quina.semantico.AnalisadorSemantico;
import quinas.analysis.DepthFirstAdapter;
import quinas.lexer.Lexer;
import quinas.node.EOF;
import quinas.node.Node;
import quinas.node.Start;
import quinas.node.Token;
import quinas.parser.Parser;

public class Main {

	public static void main(String[] args) {
		try {
			// Usa o arquivo passado por argumento (.qui) ou o arquivo padrao do projeto
			String file = (args.length > 0) ? args[0] : "expressao.qui";

			Lexer lex = new Lexer(
					new PushbackReader(new FileReader(file, StandardCharsets.UTF_8), 1024));

			Parser p = new Parser(lex);
			Start tree = p.parse();

			// 1. Gera a arvore AST formatada e salva em arvore_ast.txt
			File outputFile = new File("arvore_ast.txt");
			try (PrintWriter writer = new PrintWriter(new FileWriter(outputFile, StandardCharsets.UTF_8))) {
				printAST(tree, writer);
			}

			System.out.println("=== ARVORE SINTATICA ABSTRATA (AST) GERADA COM SUCESSO ===");
			System.out.println("Arquivo de entrada: " + file);
			System.out.println("AST gravada em: " + outputFile.getAbsolutePath());
			System.out.println("==========================================================");

			// 2. Executa a Analise Semantica 
			tree.apply(new AnalisadorSemantico());
			System.out.println("=== ANALISE SEMANTICA CONCLUIDA COM SUCESSO ===");

			// 3. Executa a Geracao de Codigo Alvo em Haskell
			GeradorHaskell gerador = new GeradorHaskell();
			tree.apply(gerador);
			String hsPath = (args.length > 1) ? args[1] : "saida.hs";
			File hsFile = new File(hsPath);
			try (PrintWriter hsWriter = new PrintWriter(new FileWriter(hsFile, StandardCharsets.UTF_8))) {
				hsWriter.print(gerador.getCodigo());
			}
			System.out.println("=== CODIGO HASKELL GERADO COM SUCESSO ===");
			System.out.println("Arquivo Haskell: " + hsFile.getAbsolutePath());
			System.out.println("=========================================");

			// 4. Abre a interface grafica Swing da AST
			try {
				tree.apply(new ASTDisplay());
			} catch (java.awt.HeadlessException e) {
				// Ignora se estiver executando em ambiente sem tela grafica
			}
		} catch (RuntimeException e) {
			// Exibe apenas a mensagem limpa de erro semantico
			System.err.println(e.getMessage());
		} catch (Exception e) {
			System.out.println("Erro: " + e.getMessage());
			e.printStackTrace();
		}
	}

	/**
	 * Percorre a AST e imprime de forma hierarquica (identada com galhos).
	 */
	public static void printAST(Start tree, PrintWriter pw) {
		tree.apply(new DepthFirstAdapter() {
			private int depth = 0;

			private void printIndent() {
				for (int i = 0; i < depth; i++) {
					pw.print("  | ");
				}
			}

			@Override
			public void defaultIn(Node node) {
				printIndent();
				pw.println(node.getClass().getSimpleName());
				depth++;
			}

			@Override
			public void defaultOut(Node node) {
				depth--;
			}

			@Override
			public void defaultCase(Node node) {
				if (node instanceof EOF) {
					return;
				}
				printIndent();
				if (node instanceof Token) {
					pw.println(((Token) node).getText() + "  (" + node.getClass().getSimpleName() + ")");
				} else {
					pw.println(node.getClass().getSimpleName());
				}
			}
		});
		pw.flush();
	}
}