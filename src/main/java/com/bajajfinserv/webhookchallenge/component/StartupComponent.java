package com.bajajfinserv.webhookchallenge.component;

import com.bajajfinserv.webhookchallenge.dto.WebhookGenerateRequest;
import com.bajajfinserv.webhookchallenge.dto.WebhookGenerateResponse;
import com.bajajfinserv.webhookchallenge.dto.SolutionSubmissionRequest;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class StartupComponent implements CommandLineRunner {

    private final WebClient webClient;

    public StartupComponent() {
        this.webClient = WebClient.builder()
                .baseUrl("https://bfhldevapigw.healthrx.co.in")
                .build();
    }

    @Override
    public void run(String... args) throws Exception {
        System.out.println("Starting Bajaj Finserv Webhook Challenge...");
        
        try {
            // Step 1: Generate webhook
            WebhookGenerateResponse webhookResponse = generateWebhook();
            System.out.println("Webhook generated successfully!");
            System.out.println("Webhook URL: " + webhookResponse.getWebhook());
            
            // Step 2: Get the SQL solution based on registration number
            String sqlSolution = getSqlSolution();
            System.out.println("SQL Solution prepared: " + sqlSolution);
            
            // Step 3: Submit the solution
            submitSolution(webhookResponse.getAccessToken(), sqlSolution);
            System.out.println("Solution submitted successfully!");
            
        } catch (Exception e) {
            System.err.println("Error occurred: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private WebhookGenerateResponse generateWebhook() {
        WebhookGenerateRequest request = new WebhookGenerateRequest(
    "Mohith G K",         
    "22BAI1085", 
    "mohith.gk2022@vitstudent.ac.in"   
);


        // Send POST request to generate webhook
        return webClient.post()
                .uri("/hiring/generateWebhook/JAVA")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(WebhookGenerateResponse.class)
                .block(); // This blocks and waits for the response
    }

    private String getSqlSolution() {
        // Get the registration number to determine which question to solve
        String regNo = "REG12347"; // Replace with your actual registration number
        
        // Extract last two digits
        String lastTwoDigits = regNo.substring(regNo.length() - 2);
        int lastTwoDigitsInt = Integer.parseInt(lastTwoDigits);
        
        if (lastTwoDigitsInt % 2 == 1) { // Odd - Question 1
            return getQuestion1Solution();
        } else { // Even - Question 2
            return getQuestion2Solution();
        }
    }

    private String getQuestion1Solution() {
        // Question 1: Find the highest salary not credited on 1st day of month
        // with employee details (name, age, department)
        
        return """
            SELECT 
                p.AMOUNT as SALARY,
                CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) as NAME,
                TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) as AGE,
                d.DEPARTMENT_NAME
            FROM PAYMENTS p
            JOIN EMPLOYEE e ON p.EMP_ID = e.EMP_ID
            JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID
            WHERE DAY(p.PAYMENT_TIME) != 1
            ORDER BY p.AMOUNT DESC
            LIMIT 1
            """;
    }

    private String getQuestion2Solution() {
        // Question 2: Count younger employees in same department for each employee
        
        return """
            SELECT 
                e1.EMP_ID,
                e1.FIRST_NAME,
                e1.LAST_NAME,
                d.DEPARTMENT_NAME,
                COUNT(e2.EMP_ID) as YOUNGER_EMPLOYEES_COUNT
            FROM EMPLOYEE e1
            JOIN DEPARTMENT d ON e1.DEPARTMENT = d.DEPARTMENT_ID
            LEFT JOIN EMPLOYEE e2 ON e1.DEPARTMENT = e2.DEPARTMENT 
                AND e2.DOB > e1.DOB
            GROUP BY e1.EMP_ID, e1.FIRST_NAME, e1.LAST_NAME, d.DEPARTMENT_NAME
            ORDER BY e1.EMP_ID DESC
            """;
    }

    private void submitSolution(String accessToken, String sqlSolution) {
        // Create submission request
        SolutionSubmissionRequest request = new SolutionSubmissionRequest(sqlSolution);

        // Submit the solution with JWT token
        webClient.post()
                .uri("/hiring/testWebhook/JAVA")
                .header(HttpHeaders.AUTHORIZATION, accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(String.class)
                .block();
    }
}