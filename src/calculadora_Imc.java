import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

public class calculadora_Imc {

    // Registro imutável de cada avaliação
    public record AvaliacaoIMC(
            LocalDateTime dataHora,
            String sexo,
            int idadeAnos,
            double peso,
            double altura,
            double imc,
            String classificacao,
            String ressalva
    ) {}

    // Parâmetros oficiais da OMS (L, M, S) para cálculo do Escore-Z
    private record ParametrosOMS(double L, double M, double S) {}

    private static final Map<String, ParametrosOMS> TABELA_OMS_MENINOS = new HashMap<>();
    private static final Map<String, ParametrosOMS> TABELA_OMS_MENINAS = new HashMap<>();

    static {
        // Exemplos oficiais da OMS (idade em anos exatos -> L, M, S)
        // Em um sistema completo, carrega-se de um arquivo CSV com todos os 240 meses
        TABELA_OMS_MENINOS.put("3",  new ParametrosOMS(-0.1783, 15.5784, 0.08023));
        TABELA_OMS_MENINOS.put("5",  new ParametrosOMS(-0.3387, 15.2641, 0.08390));
        TABELA_OMS_MENINOS.put("10", new ParametrosOMS(-0.8858, 16.4433, 0.10591));
        TABELA_OMS_MENINOS.put("15", new ParametrosOMS(-0.8712, 19.7744, 0.11971));

        TABELA_OMS_MENINAS.put("3",  new ParametrosOMS(-0.1932, 15.3834, 0.08469));
        TABELA_OMS_MENINAS.put("5",  new ParametrosOMS(-0.4426, 15.2441, 0.09131));
        TABELA_OMS_MENINAS.put("10", new ParametrosOMS(-0.8654, 16.6111, 0.11666));
        TABELA_OMS_MENINAS.put("15", new ParametrosOMS(-0.8229, 20.2116, 0.12872));
    }

    public static void main(String[] args) {
        Locale ptBR = Locale.forLanguageTag("pt-BR");
        Scanner scanner = new Scanner(System.in).useLocale(ptBR);
        List<AvaliacaoIMC> historico = new ArrayList<>();

        System.out.print("Digite o sexo biológico (M/F): ");
        String sexo = scanner.next().trim().toUpperCase();

        System.out.print("Digite a idade em anos: ");
        int idade = scanner.nextInt();

        System.out.print("Digite o peso em kg (ex: 14,5): ");
        double peso = scanner.nextDouble();

        System.out.print("Digite a altura em metros (ex: 0,95): ");
        double altura = scanner.nextDouble();

        if (peso <= 0 || altura <= 0 || idade < 0 || (!sexo.equals("M") && !sexo.equals("F"))) {
            System.out.println("Dados inválidos. Verifique os valores digitados.");
            scanner.close();
            return;
        }

        AvaliacaoIMC avaliacao = gerarAvaliacao(sexo, idade, peso, altura);
        historico.add(avaliacao);

        exibirAvaliacao(avaliacao, ptBR);

        List<AvaliacaoIMC> historicoImutavel = Collections.unmodifiableList(historico);
        System.out.println("\nRegistros salvos no histórico imutável: " + historicoImutavel.size());

        scanner.close();
    }

    private static AvaliacaoIMC gerarAvaliacao(String sexo, int idade, double peso, double altura) {
        double imc = peso / (altura * altura);
        String classificacao;
        String ressalva;

        if (idade < 20) {
            classificacao = classificarCriancaAdolescente(imc, idade, sexo);
            ressalva = "RESSALVA: Para crianças e adolescentes, o diagnóstico usa as curvas da OMS " +
                    "(Escore-Z por idade e sexo) e NÃO os pontos de corte fixos de adultos.";
        } else {
            classificacao = classificarAdulto(imc);
            ressalva = "Classificação baseada nos pontos de corte padrão da OMS para adultos.";
        }

        return new AvaliacaoIMC(LocalDateTime.now(), sexo, idade, peso, altura, imc, classificacao, ressalva);
    }

    private static String classificarCriancaAdolescente(double imc, int idade, String sexo) {
        Map<String, ParametrosOMS> tabela = sexo.equals("M") ? TABELA_OMS_MENINOS : TABELA_OMS_MENINAS;
        ParametrosOMS p = tabela.get(String.valueOf(idade));

        if (p == null) {
            return "Idade não cadastrada na tabela de exemplo (use 3, 5, 10 ou 15 anos para testar)";
        }

        // Fórmula oficial da OMS para calcular o Escore-Z: Z = ((IMC / M)^L - 1) / (L * S)
        double escoreZ = (Math.pow(imc / p.M(), p.L()) - 1.0) / (p.L() * p.S());

        // Classificação oficial do Ministério da Saúde / OMS
        if (escoreZ < -3.0) return String.format("Magreza acentuada (Escore-Z: %.2f)", escoreZ);
        if (escoreZ < -2.0) return String.format("Magreza / Abaixo do peso (Escore-Z: %.2f)", escoreZ);
        if (escoreZ <= 1.0) return String.format("Peso adequado / Eutrofia (Escore-Z: %.2f)", escoreZ);

        if (idade < 5) {
            if (escoreZ <= 2.0) return String.format("Risco de sobrepeso (Escore-Z: %.2f)", escoreZ);
            if (escoreZ <= 3.0) return String.format("Sobrepeso (Escore-Z: %.2f)", escoreZ);
            return String.format("Obesidade (Escore-Z: %.2f)", escoreZ);
        } else {
            if (escoreZ <= 2.0) return String.format("Sobrepeso (Escore-Z: %.2f)", escoreZ);
            if (escoreZ <= 3.0) return String.format("Obesidade (Escore-Z: %.2f)", escoreZ);
            return String.format("Obesidade grave (Escore-Z: %.2f)", escoreZ);
        }
    }

    private static String classificarAdulto(double imc) {
        if (imc < 18.5) return "Abaixo do peso";
        if (imc < 25.0) return "Peso normal";
        if (imc < 30.0) return "Sobrepeso";
        if (imc < 35.0) return "Obesidade grau I";
        if (imc < 40.0) return "Obesidade grau II";
        return "Obesidade grau III";
    }

    private static void exibirAvaliacao(AvaliacaoIMC av, Locale locale) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        System.out.println("\n--- RESULTADO DA AVALIAÇÃO ---");
        System.out.println("Data/Hora: " + av.dataHora().format(fmt));
        System.out.println(String.format(locale, "Seu IMC é: %.2f", av.imc()));
        System.out.println("Classificação: " + av.classificacao());
        System.out.println("Observação: " + av.ressalva());
    }
}
