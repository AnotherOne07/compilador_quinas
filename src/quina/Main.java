package quina;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.PushbackReader;
import java.nio.charset.StandardCharsets;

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
			String file = "expressao.quinas";
			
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
			System.out.println("Arquivo gravado em: " + outputFile.getAbsolutePath());
			System.out.println("(No Eclipse, clique no projeto e aperte F5 para atualizar a exibicao)");
			System.out.println("==========================================================");

			// 2. Imprime no console tambem
			PrintWriter consoleWriter = new PrintWriter(System.out, true, StandardCharsets.UTF_8);
			printAST(tree, consoleWriter);

			// 3. Abre a interface grafica Swing
			try {
				tree.apply(new ASTDisplay());
			} catch (java.awt.HeadlessException e) {
				// Ignora se estiver executando em ambiente sem tela grafica (como terminal puro)
			}
		}
		catch (Exception e) {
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


