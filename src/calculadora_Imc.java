import java.util.Locale;
import java.util.Scanner;

public class calculadora_Imc {

    public static void main(String[] args) {
        Locale ptBR = Locale.forLanguageTag("pt-BR");
        Scanner scanner = new Scanner(System.in).useLocale(ptBR);

        System.out.print("Digite seu peso em kg (ex: 70,5): ");
        double peso = scanner.nextDouble();

        System.out.print("Digite sua altura em metros (ex: 1,75): ");
        double altura = scanner.nextDouble();

        if (peso <= 0 || altura <= 0) {
            System.out.println("Peso e altura devem ser maiores que zero.");
            return;
        }

        double imc = peso / (altura * altura);

        System.out.println(String.format(ptBR, "Seu IMC é %.2f", imc));
        System.out.println("Classificação: " + classificar(imc));

        scanner.close();
    }

    private static String classificar(double imc) {
        if (imc < 18.5) return "Abaixo do peso";
        if (imc < 25.0) return "Peso normal";
        if (imc < 30.0) return "Sobrepeso";
        if (imc < 35.0) return "Obesidade grau I";
        if (imc < 40.0) return "Obesidade grau II";
        return "Obesidade grau III";
    }
}