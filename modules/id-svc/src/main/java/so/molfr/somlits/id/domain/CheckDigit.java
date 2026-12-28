package so.molfr.somlits.id.domain;

public class CheckDigit {
    public static int calculate(String digits) {

        if (digits == null || !digits.matches("[0-9]+")) {
            throw new IllegalArgumentException("Digits must contain only numbers");
        }

    int sum = 0;
    boolean doubleDigit = true;

    for (int i = digits.length() - 1; i >= 0; i--) {

        int digit = digits.charAt(i) - '0';

        if (doubleDigit) {
            digit *= 2;

            if (digit > 9) {
                digit -= 9;
            }
        }
        sum += digit;
        doubleDigit = !doubleDigit;
    }

    return (10 - sum % 10) % 10;
}
    public static boolean isValid(String digits) {

        if (digits == null || !digits.matches("[0-9]{2,}")) {
            return false;
        }
        String number = digits.substring(0, digits.length() - 1);
        int checkDigit = digits.charAt(digits.length() - 1) - '0';

        return calculate(number) == checkDigit;
    }
}
