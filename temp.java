public class temp {
    public static void main(String[] args) {
        String input = ".4,234.4.444.2.421";
        String result = convertToProperNumber(input);
        System.out.println(result); // Expected Output: 4325.421
    }

    public static String convertToProperNumber(String str) {
        String substr = "";
        String restStr = "";
        for (int i = str.length()-1; i >=0; i--) {
            if (str.charAt(i)=='.') {
                substr = str.substring(i);
                restStr = str.substring(0, i).replace(".", "");
                break;
                
            }
        }
        return restStr + substr;
    }
}
