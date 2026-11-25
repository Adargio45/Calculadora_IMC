import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class calculadora_Imc {

    // 'record' garante que cada avaliação criada seja IMUTÁVEL (não possui setters)
    public record AvaliacaoIMC(
            LocalDateTime dataHora,
            int idadeAnos,
            double peso,
            double altura,
            double imc,
            String classificacao,
            String ressalva
    ) {}

    public static void main(String[] args) {
        Locale ptBR = Locale.forLanguageTag("pt-BR");
        Scanner scanner = new Scanner(System.in).useLocale(ptBR);

        // Lista que guarda o histórico de avaliações na sessão
        List<AvaliacaoIMC> historico = new ArrayList<>();

        System.out.print("Digite sua idade em anos: ");
        int idade = scanner.nextInt();

        System.out.print("Digite seu peso em kg (ex: 70,5): ");
        double peso = scanner.nextDouble();

        System.out.print("Digite sua altura em metros (ex: 1,75): ");
        double altura = scanner.nextDouble();

        if (peso <= 0 || altura <= 0 || idade < 0) {
            System.out.println("Valores inválidos. Peso e altura devem ser maiores que zero.");
            scanner.close();
            return;
        }

        AvaliacaoIMC novaAvaliacao = gerarAvaliacao(idade, peso, altura);
        historico.add(novaAvaliacao);

        // Exibição do resultado
        exibirAvaliacao(novaAvaliacao, ptBR);

        // Exemplo de acesso seguro ao histórico imutável
        List<AvaliacaoIMC> historicoSomenteLeitura = Collections.unmodifiableList(historico);
        System.out.println("\nTotal de registros imutáveis no histórico: " + historicoSomenteLeitura.size());

        scanner.close();
    }

    private static AvaliacaoIMC gerarAvaliacao(int idade, double peso, double altura) {
        double imc = peso / (altura * altura);
        String classificacao;
        String ressalva;

        if (idade < 20) {
            classificacao = "Avaliação via curva de crescimento (Escore-Z / Percentil)";
            ressalva = "RESSALVA: Para crianças e adolescentes (menores de 20 anos), o IMC não utiliza " +
                    "os mesmos pontos de corte de adultos. A classificação depende da idade exata " +
                    "(em meses) e do sexo biológico nas curvas da OMS.";
        } else {
            classificacao = classificarAdulto(imc);
            ressalva = "Classificação baseada nos pontos de corte padrão da OMS para adultos.";
        }

        return new AvaliacaoIMC(LocalDateTime.now(), idade, peso, altura, imc, classificacao, ressalva);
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
