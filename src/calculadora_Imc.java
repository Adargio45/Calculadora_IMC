import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

public class calculadora_Imc {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // Registro imutável de cada avaliação
    public record AvaliacaoIMC(
            LocalDate dataNascimento,
            LocalDate dataAvaliacao,
            int idadeMeses,
            String sexo,
            double peso,
            double altura,
            double imc,
            String classificacao,
            String ressalva
    ) {}

    // Parâmetros LMS da OMS
    private record ParametrosOMS(double L, double M, double S) {}

    /*
     * Tabelas mensais:
     *
     * 0 a 60 meses: padrão OMS 2006.
     * 61 a 228 meses: referência OMS 2007.
     *
     * As tabelas começam vazias intencionalmente.
     * Devem ser preenchidas com os dados oficiais da OMS.
     */

    private static final Map<Integer, ParametrosOMS>
            OMS_MENINOS_0_60 = new HashMap<>();

    private static final Map<Integer, ParametrosOMS>
            OMS_MENINAS_0_60 = new HashMap<>();

    private static final Map<Integer, ParametrosOMS>
            OMS_MENINOS_61_228 = new HashMap<>();

    private static final Map<Integer, ParametrosOMS>
            OMS_MENINAS_61_228 = new HashMap<>();

    /*
     * Preserve suas tabelas anuais originais:
     *
     * TABELA_OMS_MENINOS
     * TABELA_OMS_MENINAS
     *
     * Elas podem continuar no projeto como referência histórica,
     * mas não serão utilizadas no cálculo mensal.
     */

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in).useLocale(PT_BR);

        List<AvaliacaoIMC> historico = new ArrayList<>();

        try {
            System.out.print("Digite o sexo biológico (M/F): ");
            String sexo = scanner.nextLine().trim().toUpperCase();

            System.out.print("Digite a data de nascimento (dd/MM/yyyy): ");
            LocalDate nascimento =
                    LocalDate.parse(scanner.nextLine(), FORMATO_DATA);

            System.out.print("Digite a data da avaliação (dd/MM/yyyy): ");
            LocalDate dataAvaliacao =
                    LocalDate.parse(scanner.nextLine(), FORMATO_DATA);

            System.out.print("Digite o peso em kg (ex: 14,5): ");
            double peso = scanner.nextDouble();

            System.out.print("Digite a altura em metros (ex: 0,95): ");
            double altura = scanner.nextDouble();

            if (!sexo.equals("M") && !sexo.equals("F")) {
                System.out.println("Sexo inválido. Utilize M ou F.");
                return;
            }

            if (nascimento.isAfter(dataAvaliacao)) {
                System.out.println(
                        "A data de nascimento não pode ser posterior à avaliação."
                );
                return;
            }

            if (peso <= 0 || altura <= 0) {
                System.out.println("Peso e altura devem ser maiores que zero.");
                return;
            }

            AvaliacaoIMC avaliacao = gerarAvaliacao(
                    nascimento,
                    dataAvaliacao,
                    sexo,
                    peso,
                    altura
            );

            historico.add(avaliacao);

            exibirAvaliacao(avaliacao);

            List<AvaliacaoIMC> historicoImutavel =
                    Collections.unmodifiableList(historico);

            System.out.println(
                    "\nRegistros no histórico: " + historicoImutavel.size()
            );

        } catch (java.time.format.DateTimeParseException e) {
            System.out.println(
                    "Data inválida. Utilize o formato dd/MM/yyyy."
            );
        } catch (java.util.InputMismatchException e) {
            System.out.println("Valor numérico inválido.");
        } finally {
            scanner.close();
        }
    }

    private static AvaliacaoIMC gerarAvaliacao(
            LocalDate nascimento,
            LocalDate dataAvaliacao,
            String sexo,
            double peso,
            double altura
    ) {

        // Calcula os meses completos entre as duas datas
        int idadeMeses = (int) ChronoUnit.MONTHS.between(
                nascimento,
                dataAvaliacao
        );

        double imc = peso / (altura * altura);

        String classificacao;
        String ressalva;

        if (idadeMeses < 240) {

            classificacao = classificarCriancaAdolescente(
                    imc,
                    idadeMeses,
                    sexo
            );

            ressalva = "Classificação pediátrica baseada no IMC por idade "
                    + "e sexo. Depende da disponibilidade dos parâmetros "
                    + "oficiais da OMS.";

        } else {

            classificacao = classificarAdulto(imc);

            ressalva = "Classificação pelo IMC para adultos.";
        }

        return new AvaliacaoIMC(
                nascimento,
                dataAvaliacao,
                idadeMeses,
                sexo,
                peso,
                altura,
                imc,
                classificacao,
                ressalva
        );
    }

    private static String classificarCriancaAdolescente(
            double imc,
            int idadeMeses,
            String sexo
    ) {

        Map<Integer, ParametrosOMS> tabela;

        // OMS 2006: nascimento até 60 meses
        if (idadeMeses <= 60) {

            tabela = sexo.equals("M")
                    ? OMS_MENINOS_0_60
                    : OMS_MENINAS_0_60;

            // OMS 2007: 61 até 228 meses
        } else if (idadeMeses <= 228) {

            tabela = sexo.equals("M")
                    ? OMS_MENINOS_61_228
                    : OMS_MENINAS_61_228;

        } else {

            return "Referência OMS não cadastrada para esta idade.";
        }

        ParametrosOMS parametros = tabela.get(idadeMeses);

        if (parametros == null) {
            return "Parâmetros OMS não cadastrados para "
                    + idadeMeses + " meses. "
                    + "Não é possível calcular o Escore-Z com segurança.";
        }

        double escoreZ = calcularEscoreZ(imc, parametros);

        if (!Double.isFinite(escoreZ)) {
            return "Não foi possível calcular o Escore-Z.";
        }

        return classificarEscoreZ(escoreZ, idadeMeses);
    }

    // Fórmula LMS da OMS
    private static double calcularEscoreZ(
            double imc,
            ParametrosOMS p
    ) {

        if (imc <= 0 || p.M() <= 0 || p.S() <= 0) {
            throw new IllegalArgumentException(
                    "Parâmetros inválidos para o cálculo LMS."
            );
        }

        // Caso especial: quando L = 0
        if (p.L() == 0.0) {
            return Math.log(imc / p.M()) / p.S();
        }

        return (
                Math.pow(imc / p.M(), p.L()) - 1.0
        ) / (
                p.L() * p.S()
        );
    }

    private static String classificarEscoreZ(
            double z,
            int idadeMeses
    ) {

        if (z < -3.0) {
            return String.format(
                    PT_BR,
                    "Magreza acentuada (Escore-Z: %.2f)", z
            );
        }

        if (z < -2.0) {
            return String.format(
                    PT_BR,
                    "Magreza (Escore-Z: %.2f)", z
            );
        }

        // Referência para menores de 5 anos
        if (idadeMeses <= 60) {

            if (z <= 1.0) {
                return String.format(
                        PT_BR,
                        "Eutrofia (Escore-Z: %.2f)", z
                );
            }

            if (z <= 2.0) {
                return String.format(
                        PT_BR,
                        "Risco de sobrepeso (Escore-Z: %.2f)", z
                );
            }

            if (z <= 3.0) {
                return String.format(
                        PT_BR,
                        "Sobrepeso (Escore-Z: %.2f)", z
                );
            }

            return String.format(
                    PT_BR,
                    "Obesidade (Escore-Z: %.2f)", z
            );
        }

        // Referência para 5 a 19 anos
        if (z <= 1.0) {
            return String.format(
                    PT_BR,
                    "Eutrofia (Escore-Z: %.2f)", z
            );
        }

        if (z <= 2.0) {
            return String.format(
                    PT_BR,
                    "Sobrepeso (Escore-Z: %.2f)", z
            );
        }

        return String.format(
                PT_BR,
                "Obesidade (Escore-Z: %.2f)", z
        );
    }

    private static String classificarAdulto(double imc) {

        if (imc < 18.5) return "Abaixo do peso";
        if (imc < 25.0) return "Peso normal";
        if (imc < 30.0) return "Sobrepeso";
        if (imc < 35.0) return "Obesidade grau I";
        if (imc < 40.0) return "Obesidade grau II";

        return "Obesidade grau III";
    }

    private static void exibirAvaliacao(AvaliacaoIMC av) {

        Period idade = Period.between(
                av.dataNascimento(),
                av.dataAvaliacao()
        );

        System.out.println("\n--- RESULTADO DA AVALIAÇÃO ---");

        System.out.println(
                "Nascimento: " + av.dataNascimento().format(FORMATO_DATA)
        );

        System.out.println(
                "Data da avaliação: "
                        + av.dataAvaliacao().format(FORMATO_DATA)
        );

        System.out.println(
                "Idade: " + idade.getYears() + " anos e "
                        + idade.getMonths() + " meses"
        );

        System.out.printf(
                PT_BR,
                "IMC: %.2f%n",
                av.imc()
        );

        System.out.println("Classificação: " + av.classificacao());

        System.out.println("Observação: " + av.ressalva());
    }
}