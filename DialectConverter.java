import java.io.*;
import java.net.*;
import java.util.Scanner;
import org.json.*;

public class DialectConverter {
    private static final String API_URL = "https://opendict.korean.go.kr/api/search";
    private static final String API_KEY = "857DF1E2436CDB1CD7471884FD90249B";

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in, "UTF-8");
        System.out.print("방언을 입력하세요: ");
        String dialect = scanner.nextLine();
        scanner.close();

        try {
            // API 호출 (방언 검색)
            String query = URLEncoder.encode(dialect, "UTF-8");
            String requestUrl = API_URL + "?key=" + API_KEY + "&q=" + query + "&req_type=json&advanced=y&method=exact";
            
            URL url = new URL(requestUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            
            int responseCode = conn.getResponseCode();
            
            // 응답 읽기
            BufferedReader reader;
            if (responseCode == 200) {
                reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            } else {
                reader = new BufferedReader(new InputStreamReader(conn.getErrorStream(), "UTF-8"));
            }
            
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();
            conn.disconnect();
            
            String responseStr = response.toString();
            
            if (responseStr.isEmpty() || !responseStr.trim().startsWith("{")) {
                System.out.println("API가 올바른 JSON을 반환하지 않았습니다.");
                System.out.println("응답: " + responseStr.substring(0, Math.min(200, responseStr.length())));
                return;
            }
            
            // JSON 파싱
            JSONObject json = new JSONObject(responseStr);
            JSONObject channel = json.getJSONObject("channel");
            
            // total이 0이면 결과 없음
            int total = channel.getInt("total");
            if (total == 0) {
                System.out.println("\n'" + dialect + "'에 대한 결과를 찾을 수 없습니다.");
                return;
            }
            
            // item 처리 (단일 또는 배열)
            Object itemObj = channel.get("item");
            JSONArray items;
            if (itemObj instanceof JSONArray) {
                items = (JSONArray) itemObj;
            } else {
                items = new JSONArray();
                items.put(itemObj);
            }
            
            if (items.length() > 0) {
                JSONObject item = items.getJSONObject(0);
                String standardWord = item.optString("word", dialect);
                
                // definition이나 sense 필드에서 뜻 가져오기
                String definition = "";
                if (item.has("sense")) {
                    Object senseObj = item.get("sense");
                    if (senseObj instanceof JSONObject) {
                        definition = ((JSONObject) senseObj).optString("definition", "정의 없음");
                    } else {
                        definition = senseObj.toString();
                    }
                } else {
                    definition = item.optString("definition", "정의 없음");
                }
                
                // 결과 JSON 생성
                JSONObject result = new JSONObject();
                result.put("방언", dialect);
                result.put("표준어", standardWord);
                result.put("뜻", definition);
                result.put("검색시간", new java.util.Date().toString());
                
                // JSON 파일로 저장
                FileWriter file = new FileWriter("result.json");
                file.write(result.toString(4));
                file.close();
                
                // 결과 출력
                System.out.println("\n===================");
                System.out.println("표준어: " + standardWord);
                System.out.println("뜻: " + definition);
                System.out.println("===================");
                System.out.println("\nresult.json 파일로 저장되었습니다!");
            }
            
        } catch (Exception e) {
            System.out.println("\n오류 발생: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
