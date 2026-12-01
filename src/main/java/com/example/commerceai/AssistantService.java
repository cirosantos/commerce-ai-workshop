package com.example.commerceai;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
class AssistantService {
  private static final String RULES = "You are a careful commerce assistant. Never invent prices, inventory, product specifications or order status. If data is missing, say so.";
  private final RestClient http; private final ObjectMapper json; private final String model;
  AssistantService(RestClient openAiRestClient, ObjectMapper json, @Value("${app.openai.model}") String model) {
    this.http=openAiRestClient; this.json=json; this.model=model;
  }
  String ask(String question) {
    Map<String,Object> req=new LinkedHashMap<>();
    req.put("model",model); req.put("instructions",RULES); req.put("input",question); req.put("max_output_tokens",500);
    return text(call(req));
  }
  ProductIntent intent(String question) {
    Map<String,Object> schema=Map.of("type","object",
      "properties",Map.of(
        "intent",Map.of("type","string","enum",List.of("product_search","product_comparison","general_question")),
        "category",Map.of("type",List.of("string","null")),
        "budget",Map.of("type",List.of("number","null")),
        "budgetOperator", Map.of(
                "type", List.of("string", "null"),
                "enum", Arrays.asList(
                        "LESS_THAN",
                        "LESS_THAN_OR_EQUAL",
                        null
                )
        ),
        "mustHave",Map.of("type","array","items",Map.of("type","string")),
        "clarifyingQuestion",Map.of("type",List.of("string","null"))),
        "required", List.of(
                "intent",
                "category",
                "budget",
                "budgetOperator",
                "mustHave",
                "clarifyingQuestion"),
      "additionalProperties",false);
    Map<String,Object> format=Map.of("type","json_schema","name","product_intent","strict",true,"schema",schema);
    Map<String,Object> req=new LinkedHashMap<>();
    req.put("model",model);
    req.put("instructions",
            RULES +
                    " Extract shopping intent. Never invent missing values." +
                    " Extract budgetOperator as LESS_THAN when the user says under or below." +
                    " Use LESS_THAN_OR_EQUAL when the user says up to or at most." +
                    " Use null when no budget is specified." +
                    " Keep mustHave limited to product characteristics, not price constraints."
    );
    req.put("input",question);
    req.put("text",Map.of("format",format)); req.put("max_output_tokens",400);
    try { return json.readValue(text(call(req)),ProductIntent.class); }
    catch(Exception e) { throw new IllegalStateException("Could not parse structured response.",e); }
  }
  String commerce(String question) {
    List<Map<String,Object>> tools=toolDefinitions();
    Map<String,Object> req=new LinkedHashMap<>();
    req.put("model",model); req.put("instructions",RULES+" Use search_products for product questions. State only facts returned by tools.");
    req.put("input",question); req.put("tools",tools); req.put("max_output_tokens",600);
    JsonNode first=call(req); List<Map<String,Object>> outputs=new ArrayList<>();
    for(JsonNode item:first.path("output")) {
      if(!"function_call".equals(item.path("type").asText())) continue;
      JsonNode args;
      try { args=json.readTree(item.path("arguments").asText()); }
      catch(Exception e) { throw new IllegalStateException("Invalid tool arguments.",e); }
      String result=dispatch(item.path("name").asText(),args);
      outputs.add(Map.of("type","function_call_output","call_id",item.path("call_id").asText(),"output",result));
    }
    if(outputs.isEmpty()) return text(first);
    Map<String,Object> next=new LinkedHashMap<>();
    next.put("model",model); next.put("previous_response_id",first.path("id").asText());
    next.put("input",outputs); next.put("tools",tools);
    next.put("instructions",RULES+" Answer using tool results only; say when no matching product exists.");
    next.put("max_output_tokens",600);
    return text(call(next));
  }
  private JsonNode call(Map<String,Object> body) {
    JsonNode response=http.post().uri("/v1/responses").body(body).retrieve().body(JsonNode.class);
    if(response==null) throw new IllegalStateException("Empty LLM response");
    return response;
  }
  private String text(JsonNode response) {
    String direct=response.path("output_text").asText("");
    if(!direct.isBlank()) return direct;
    StringBuilder out=new StringBuilder();
    for(JsonNode item:response.path("output")) for(JsonNode c:item.path("content"))
      if("output_text".equals(c.path("type").asText())) out.append(c.path("text").asText());
    if(out.isEmpty()) throw new IllegalStateException("No text output in provider response");
    return out.toString();
  }
  private List<Map<String,Object>> toolDefinitions() {
    Map<String,Object> params=Map.of("type","object","properties",
      Map.of("query",Map.of("type","string","description","Product name, category or keywords")),
      "required",List.of("query"),"additionalProperties",false);
    return List.of(Map.of("type","function","name","search_products",
      "description","Search the sample commerce catalog.","parameters",params,"strict",true));
  }
  private String dispatch(String name,JsonNode args) {
    if(!"search_products".equals(name)) throw new IllegalArgumentException("Tool not allow-listed: "+name);
    String q=args.path("query").asText("").trim().toLowerCase(Locale.ROOT);
    if(q.isBlank() || q.length()>100) throw new IllegalArgumentException("Invalid query");
    List<Map<String,Object>> catalog=List.of(
      Map.of("sku","LAP-100","name","Latitude Pro 14","category","laptop","price",new BigDecimal("1499.00"),"currency","CAD","description","14-inch business laptop, 16 GB RAM, 512 GB SSD"),
      Map.of("sku","LAP-200","name","Latitude Work 15","category","laptop","price",new BigDecimal("1899.00"),"currency","CAD","description","15-inch business laptop, 32 GB RAM, 1 TB SSD"),
      Map.of("sku","MON-300","name","UltraView 27","category","monitor","price",new BigDecimal("449.00"),"currency","CAD","description","27-inch 4K monitor with USB-C"),
      Map.of("sku","DOCK-400","name","Universal USB-C Dock","category","accessory","price",new BigDecimal("229.00"),"currency","CAD","description","USB-C dock with dual display support"));
    List<Map<String,Object>> matches=catalog.stream().filter(p ->
      (p.get("name")+" "+p.get("category")+" "+p.get("description")).toString().toLowerCase(Locale.ROOT).contains(q)
      || Arrays.stream(q.split("\\s+")).anyMatch(t ->
        (p.get("name")+" "+p.get("category")+" "+p.get("description")).toString().toLowerCase(Locale.ROOT).contains(t))).toList();
    try { return json.writeValueAsString(matches); } catch(Exception e) { throw new IllegalStateException(e); }
  }
}
