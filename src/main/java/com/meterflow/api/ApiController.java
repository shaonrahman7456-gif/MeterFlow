package com.meterflow.api;
import com.meterflow.domain.*; import com.meterflow.repo.*; import com.meterflow.service.BillingService;
import com.meterflow.service.InvoicePdfService;
import jakarta.validation.Valid; import jakarta.validation.constraints.*;
import org.springframework.http.*; import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal; import java.time.Instant;
import java.time.YearMonth; import java.util.*;
@RestController @RequestMapping("/api")
public class ApiController {
 private final CustomerRepository customers; private final UsageEventRepository events; private final PricingPlanRepository plans;
 private final SubscriptionRepository subscriptions; private final InvoiceRepository invoices; private final BillingService billing; private final InvoicePdfService invoicePdfService;
 public ApiController(CustomerRepository c,UsageEventRepository e,PricingPlanRepository p,SubscriptionRepository s,InvoiceRepository i,BillingService b,InvoicePdfService pdf){
  customers=c;events=e;plans=p;subscriptions=s;invoices=i;billing=b; invoicePdfService=pdf;
 }
 public record CustomerRequest(@NotBlank String name,@Email @NotBlank String email){}
 public record PlanRequest(@NotBlank String name,@NotBlank String metric,@NotNull @DecimalMin("0.0") BigDecimal unitPrice,
  @NotNull @DecimalMin("0.0") BigDecimal freeAllowance,@NotBlank String currency){}
 public record SubscriptionRequest(@NotNull Long customerId,@NotNull Long planId){}
 public record UsageRequest(@NotNull Long customerId,@NotBlank String metric,@NotNull @DecimalMin("0.0001") BigDecimal quantity,
  @NotNull Instant timestamp,@NotBlank String idempotencyKey){}
 public record BillRequest(@NotBlank String periodKey,@NotNull @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal taxRate){}
 @PostMapping("/customers") public Customer customer(@Valid @RequestBody CustomerRequest r){return customers.save(new Customer(r.name(),r.email()));}
 @GetMapping("/customers") public List<Customer> customers(){return customers.findAll();}
 @PostMapping("/plans") public PricingPlan plan(@Valid @RequestBody PlanRequest r){
  return plans.save(new PricingPlan(r.name(),r.metric(),r.unitPrice(),r.freeAllowance(),r.currency().toUpperCase(),1));
 }
 @GetMapping("/plans") public List<PricingPlan> plans(){return plans.findAll();}
 @PostMapping("/subscriptions") public Subscription subscribe(@Valid @RequestBody SubscriptionRequest r){
  if(!customers.existsById(r.customerId())||!plans.existsById(r.planId())) throw new IllegalArgumentException("Customer or plan not found");
  return subscriptions.save(new Subscription(r.customerId(),r.planId()));
 }
 @PostMapping("/usage-events") public ResponseEntity<?> ingest(@Valid @RequestBody List<UsageRequest> batch){
  if(batch.size()>1000) return ResponseEntity.badRequest().body(Map.of("error","Maximum 1,000 events per batch"));
  int accepted=0,duplicates=0;
  for(UsageRequest r:batch){if(events.existsByIdempotencyKey(r.idempotencyKey())){duplicates++;continue;}
   events.save(new UsageEvent(r.customerId(),r.metric(),r.quantity(),r.timestamp(),r.idempotencyKey()));accepted++;}
  return ResponseEntity.ok(Map.of("accepted",accepted,"duplicatesIgnored",duplicates));
 }
 @GetMapping("/usage-events/customer/{id}") public List<UsageEvent> usage(@PathVariable Long id){return events.findAll().stream().filter(e->e.getCustomerId().equals(id)).toList();}
 @PostMapping("/billing/{customerId}") public Invoice bill(@PathVariable Long customerId,@Valid @RequestBody BillRequest r){
  return billing.bill(customerId,r.periodKey(),r.taxRate());
 }
 @GetMapping("/invoices/customer/{id}") public List<Invoice> invoices(@PathVariable Long id){return invoices.findByCustomerIdOrderByCreatedAtDesc(id);}
 @GetMapping("/dashboard") public Map<String,Object> dashboard(){
  return Map.of("customers",customers.count(),"plans",plans.count(),"usageEvents",events.count(),"invoices",invoices.count());
 }

 @GetMapping("/analytics/revenue")
 public Map<String,Object> revenueAnalytics() {

  List<Invoice> allInvoices = invoices.findAll();
  List<Customer> allCustomers = customers.findAll();

  Map<Long,String> customerNames = new HashMap<>();
  for(Customer c : allCustomers) {
   customerNames.put(c.getId(), c.getName());
  }

  Map<String,BigDecimal> currencyTotals = new TreeMap<>();
  Map<String,Integer> currencyCounts = new TreeMap<>();
  Map<String,BigDecimal> monthlyTotals = new TreeMap<>();
  Map<String,BigDecimal> customerTotals = new TreeMap<>();

  for(Invoice inv : allInvoices) {

   String currency = inv.getCurrency();
   BigDecimal total = inv.getTotal();

   currencyTotals.merge(currency,total,BigDecimal::add);
   currencyCounts.merge(currency,1,Integer::sum);

   String month = inv.getPeriodKey();
   monthlyTotals.merge(month + "|" + currency,total,BigDecimal::add);

   String customer = customerNames.getOrDefault(
    inv.getCustomerId(),"Unknown Customer"
   );

   customerTotals.merge(
    customer + "|" + currency,total,BigDecimal::add
   );
  }

  List<Map<String,Object>> currencies = new ArrayList<>();

  for(String currency : currencyTotals.keySet()) {
   int count = currencyCounts.get(currency);
   BigDecimal total = currencyTotals.get(currency);

   currencies.add(Map.of(
    "currency",currency,
    "totalRevenue",total,
    "invoiceCount",count,
    "averageInvoice",total.divide(
     BigDecimal.valueOf(count),2,java.math.RoundingMode.HALF_UP
    )
   ));
  }

  List<Map<String,Object>> monthly = new ArrayList<>();

  for(int i=11;i>=0;i--) {
   String period = YearMonth.now().minusMonths(i).toString();

   for(String currency : currencyTotals.keySet()) {
    monthly.add(Map.of(
     "period",period,
     "currency",currency,
     "revenue",monthlyTotals.getOrDefault(
      period + "|" + currency,BigDecimal.ZERO
     )
    ));
   }
  }

  List<Map<String,Object>> customerRevenue = new ArrayList<>();

  for(Map.Entry<String,BigDecimal> entry : customerTotals.entrySet()) {
   String[] parts = entry.getKey().split("\\|",2);

   customerRevenue.add(Map.of(
    "customer",parts[0],
    "currency",parts[1],
    "revenue",entry.getValue()
   ));
  }

  customerRevenue.sort((a,b) ->
   ((BigDecimal)b.get("revenue")).compareTo(
    (BigDecimal)a.get("revenue")
   )
  );

  return Map.of(
   "totalInvoices",allInvoices.size(),
   "currencies",currencies,
   "monthlyRevenue",monthly,
   "customerRevenue",customerRevenue
  );
 }

 @GetMapping(value="/invoices/{id}/pdf", produces=MediaType.APPLICATION_PDF_VALUE)
 public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable Long id) {

  Invoice invoice = invoices.findById(id)
   .orElseThrow(() -> new IllegalArgumentException("Invoice not found"));

  Customer customer = customers.findById(invoice.getCustomerId())
   .orElseThrow(() -> new IllegalArgumentException("Customer not found"));

  byte[] pdf = invoicePdfService.generate(invoice, customer);

  return ResponseEntity.ok()
   .contentType(MediaType.APPLICATION_PDF)
   .header(HttpHeaders.CONTENT_DISPOSITION,
    ContentDisposition.attachment()
     .filename("MeterFlow-Invoice-" + id + ".pdf")
     .build().toString())
   .body(pdf);
 }
}

