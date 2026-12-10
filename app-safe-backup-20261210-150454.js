const app=document.getElementById("app");
let currentPage="dashboard";
let customers=[],plans=[];
const money=(n,c="BDT")=>`${c} ${Number(n||0).toFixed(2)}`;
const esc=s=>String(s??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
function toast(msg){const t=document.getElementById("toast");t.textContent=msg;t.classList.add("show");setTimeout(()=>t.classList.remove("show"),3500)}
async function api(url,options={}){
 const response=await fetch(url,{...options,credentials:"same-origin",headers:{"Content-Type":"application/json",...(options.headers||{})}});
 const text=await response.text();let data;try{data=text?JSON.parse(text):null}catch{data=text}
 if(!response.ok)throw new Error(data?.error||data?.message||`Request failed: ${response.status}`);
 return data;
}
function pageHead(title,desc,button=""){return `<div class="page-heading"><div><h1>${title}</h1><p>${desc}</p></div>${button}</div>`}
function table(headers,rows){return `<div class="table-wrap"><table><thead><tr>${headers.map(h=>`<th>${h}</th>`).join("")}</tr></thead><tbody>${rows||`<tr><td colspan="${headers.length}" class="empty">No records found</td></tr>`}</tbody></table></div>`}
function customerOptions(){return customers.map(c=>`<option value="${c.id}">${esc(c.name)} (#${c.id})</option>`).join("")}
function selectCustomer(){return `<div class="field"><label>SELECT CUSTOMER</label><select id="customer-select"><option value="">Choose a customer</option>${customerOptions()}</select></div>`}
async function refreshLists(){[customers,plans]=await Promise.all([api("/api/customers"),api("/api/plans")])}
async function navigate(page){
 currentPage=page;
// ===== METERFLOW ANALYTICS =====
async function analyticsPage() {
    const a = await api("/api/analytics/revenue");

    const currencies = a.currencies || [];
    const monthly = a.monthlyRevenue || [];
    const customersData = a.customerRevenue || [];

    const cards = currencies.map(c => `
        <div class="card">
            <div class="card-label">GENERATED REVENUE</div>
            <div class="card-value">${money(c.totalRevenue,c.currency)}</div>
            <div class="sub">${c.invoiceCount} invoices</div>
        </div>
        <div class="card">
            <div class="card-label">AVERAGE INVOICE</div>
            <div class="card-value">${money(c.averageInvoice,c.currency)}</div>
            <div class="sub">${esc(c.currency)} per invoice</div>
        </div>
    `).join("");

    const selectedCurrency = currencies[0]?.currency;
    const filtered = monthly.filter(x => x.currency === selectedCurrency);
    const max = Math.max(1,...filtered.map(x => Number(x.revenue)));

    const bars = filtered.map(x => `
        <div class="mf-bar-item">
            <div class="mf-bar-value">${money(x.revenue,x.currency)}</div>
            <div class="mf-bar-track">
                <div class="mf-bar" style="height:${Math.max(3,Number(x.revenue)/max*100)}%"></div>
            </div>
            <small>${esc(x.period)}</small>
        </div>
    `).join("");

    const rows = customersData.map(x => `
        <tr>
            <td><b>${esc(x.customer)}</b></td>
            <td>${esc(x.currency)}</td>
            <td><b>${money(x.revenue,x.currency)}</b></td>
        </tr>
    `).join("");

    app.innerHTML =
        pageHead("Analytics","Understand your billing and revenue performance.") +
        `<div class="cards">
            <div class="card">
                <div class="card-label">CURRENCIES</div>
                <div class="card-value">${currencies.length}</div>
                <div class="sub">Revenue categories</div>
            </div>
            ${cards || '<div class="card">No revenue data available.</div>'}
        </div>
        <div class="panel">
            <div class="panel-head">
                <h2>Monthly Revenue Trend</h2>
                <span class="pill">Live API Data</span>
            </div>
            <p class="sub">${selectedCurrency ? "Currency: "+esc(selectedCurrency) : "No revenue available"}</p>
            <div class="mf-chart">${bars || '<p class="sub">No monthly revenue records found.</p>'}</div>
        </div>
        <div class="panel">
            <h2>Revenue by Customer</h2>
            ${table(["CUSTOMER","CURRENCY","GENERATED REVENUE"],rows)}
        </div>
        <div class="notice">
            Revenue represents generated invoice amounts, not confirmed payments.
        </div>`;
}

// ===== METERFLOW NOTIFICATIONS =====
async function notificationsPage() {
    app.innerHTML = pageHead("Notifications","Review customer billing and invoice activity.") +
        `<div class="panel">
            <h2>Customer Billing Activity</h2>
            <p class="sub">Select a customer to inspect their actual invoice records.</p>
            ${selectCustomer()}
            <button class="btn" id="load-notifications">Load Notifications</button>
            <div id="notification-results" style="margin-top:20px"></div>
        </div>`;

    document.getElementById("load-notifications").onclick = async () => {
        const id = document.getElementById("customer-select").value;
        if (!id) return toast("Select a customer first");

        const result = document.getElementById("notification-results");
        result.innerHTML = '<p class="sub">Loading billing activity...</p>';

        try {
            const records = await api(`/api/invoices/customer/${id}`);

            if (!records.length) {
                result.innerHTML = '<p class="sub">No invoice activity found for this customer.</p>';
                return;
            }

            result.innerHTML = records.map(x => `
                <div class="mf-notice-item">
                    <div class="mf-notice-icon"><i data-lucide="receipt"></i></div>
                    <div style="flex:1">
                        <b>Invoice #${x.id}</b>
                        <p class="sub">Billing period: ${esc(x.periodKey)}</p>
                        <p class="sub">Amount: ${money(x.total,x.currency)}</p>
                        <small>${esc(x.createdAt || "")}</small>
                    </div>
                    <span class="pill">${esc(x.status)}</span>
                </div>
            `).join("");

            if (window.lucide) window.lucide.createIcons();

        } catch (e) {
            result.innerHTML = `<p class="sub">${esc(e.message)}</p>`;
        }
    };
}

// ===== METERFLOW SETTINGS =====
function getDefaultTaxRate() {
    const value = Number(localStorage.getItem("meterflow-tax-rate"));
    return Number.isFinite(value) && value >= 0 && value <= 1 ? value : 0.05;
}

function settingsPage() {
    const tax = getDefaultTaxRate();
    const compact = localStorage.getItem("meterflow-compact") === "true";

    app.innerHTML =
        pageHead("Settings","Manage your MeterFlow interface preferences.") +
        `<div class="grid-two">
            <div class="panel">
                <h2>Billing Preferences</h2>
                <form id="settings-form">
                    <div class="field">
                        <label>DEFAULT TAX RATE</label>
                        <input id="settings-tax" type="number" min="0" max="1" step="0.01" value="${tax}" required>
                        <p class="sub">Enter tax as a decimal. Example: 0.05 = 5%.</p>
                    </div>
                    <button class="btn">Save Preferences</button>
                </form>
            </div>
            <div class="panel">
                <h2>Interface Preferences</h2>
                <label style="display:flex;align-items:center;gap:10px;margin:18px 0">
                    <input type="checkbox" id="compact-setting" style="width:auto" ${compact ? "checked" : ""}>
                    Compact interface
                </label>
                <p class="sub">Choose a more compact or spacious display.</p>
            </div>
        </div>
        <div class="panel">
            <h2>System Information</h2>
            <p>Application: <b>MeterFlow</b></p>
            <p>Version: <b>1.0</b></p>
            <p>Database: <span class="pill">PostgreSQL</span></p>
            <p>Theme: <span class="pill">Light</span></p>
            <p class="sub">These preferences are stored in this browser. Account-level settings are not modified.</p>
        </div>`;

    document.getElementById("settings-form").onsubmit = e => {
        e.preventDefault();
        const value = Number(document.getElementById("settings-tax").value);
        if (!Number.isFinite(value) || value < 0 || value > 1) {
            return toast("Enter a tax rate between 0 and 1");
        }
        localStorage.setItem("meterflow-tax-rate",String(value));
        toast("Billing preferences saved");
    };

    document.getElementById("compact-setting").onchange = e => {
        localStorage.setItem("meterflow-compact",String(e.target.checked));
        document.body.classList.toggle("mf-compact",e.target.checked);
        toast("Interface preference updated");
    };

    document.body.classList.toggle("mf-compact",compact);
}

// ===== END NEW PAGES =====
document.querySelectorAll(".nav").forEach(b=>b.classList.toggle("active",b.dataset.page===page));
 const names={dashboard:"Dashboard",customers:"Customers",plans:"Pricing Plans",subscriptions:"Subscriptions",usage:"Usage Events",invoices:"Invoices",documentation:"API Documentation",analytics:"Analytics",notifications:"Notifications",settings:"Settings"};
 document.getElementById("page-name").textContent=names[page]||page;
 app.innerHTML='<div class="loading">Loading data...</div>';
 try{if(page!=="settings" && page!=="analytics")await refreshLists();await renderPage(page);if(window.lucide)window.lucide.createIcons()}catch(e){app.innerHTML=`<div class="panel"><h2>Unable to load page</h2><p>${esc(e.message)}</p><p class="sub">Check that Spring Boot is running and sign in as admin if requested.</p><button class="btn" onclick="navigate('${page}')">Retry</button></div>`}
}
async function renderPage(page){
 if(page==="dashboard")return dashboard();
 if(page==="customers")return customerPage();
 if(page==="plans")return plansPage();
 if(page==="subscriptions")return subscriptionsPage();
 if(page==="usage")return usagePage();
 if(page==="invoices")return invoicesPage();
 if(page==="analytics")return analyticsPage();
 if(page==="notifications")return notificationsPage();
 if(page==="settings")return settingsPage();
 if(page==="documentation"){app.innerHTML=pageHead("API Documentation","Explore and test MeterFlow REST APIs")+`<div class="panel"><h2>Swagger UI</h2><p class="sub">Explore available endpoints and request schemas.</p><a href="/swagger-ui/index.html" target="_blank"><button class="btn">Open Swagger Documentation  </button></a></div>`}
}
async function dashboard(){
 const d=await api("/api/dashboard");
 const a=await api("/api/analytics/revenue");

 const currencyCards=a.currencies.map(c=>`
 <div class="card">
  <div class="card-label">GENERATED REVENUE (${esc(c.currency)})</div>
  <div class="card-value">${money(c.totalRevenue,c.currency)}</div>
  <div class="sub">${c.invoiceCount} invoices</div>
 </div>
 <div class="card">
  <div class="card-label">AVERAGE INVOICE (${esc(c.currency)})</div>
  <div class="card-value">${money(c.averageInvoice,c.currency)}</div>
  <div class="sub">Per invoice</div>
 </div>`).join("");

 const primary=a.currencies[0];
 const monthly=primary
  ? a.monthlyRevenue.filter(x=>x.currency===primary.currency)
  : [];

 const maxRevenue=Math.max(1,...monthly.map(x=>Number(x.revenue)));
 const chart=monthly.map(x=>`
 <div style="flex:1;min-width:0;text-align:center">
  <div style="height:150px;display:flex;align-items:end;justify-content:center">
   <div title="${money(x.revenue,x.currency)}"
    style="width:65%;height:${Math.max(2,Number(x.revenue)/maxRevenue*100)}%;
    background:#39866D;border-radius:5px 5px 0 0;min-height:3px">
   </div>
  </div>
  <small>${esc(x.period.slice(5))}</small>
 </div>`).join("");

 const customerRows=a.customerRevenue.map(x=>`
 <tr>
  <td><b>${esc(x.customer)}</b></td>
  <td>${esc(x.currency)}</td>
  <td>${money(x.revenue,x.currency)}</td>
 </tr>`).join("");

 app.innerHTML=
 pageHead("Dashboard Overview",
 "Welcome to your MeterFlow billing control centre.",
 '<button class="btn" onclick="navigate(\'customers\')">+ Add Customer</button>')+

 `<div class="cards">
 ${stat("Customers",d.customers,"users")}
 ${stat("Pricing Plans",d.plans,"tags")}
 ${stat("Usage Events",d.usageEvents,"activity")}
 ${stat("Invoices",d.invoices,"receipt-text")}
 </div>

 <div class="panel">
  <div class="panel-head">
   <h2>Revenue Analytics</h2>
   <span class="pill">Live Database Data</span>
  </div>
  <p class="sub">Generated invoice revenue by currency. This is not confirmed payment revenue.</p>
  <div class="cards">${currencyCards ||
   '<p class="sub">No invoices available yet.</p>'}
  </div>
 </div>

 <div class="panel">
  <h2>Monthly Revenue Trend</h2>
  <p class="sub">${primary
   ? "Currency: "+esc(primary.currency)+" | Last 12 months"
   : "Generate invoices to view revenue trends."}</p>
  <div style="display:flex;gap:8px;align-items:end;overflow-x:auto;padding:15px 5px">
   ${chart || '<p class="sub">No revenue data available.</p>'}
  </div>
 </div>

 <div class="panel">
  <div class="panel-head">
   <h2>Revenue by Customer</h2>
   <span class="pill">${a.customerRevenue.length} records</span>
  </div>
  ${table(["CUSTOMER","CURRENCY","GENERATED REVENUE"],customerRows)}
 </div>

 <div class="grid-two">
  <div class="panel">
   <h2>Getting Started</h2>
   <p class="sub">Manage customers, create pricing plans, register subscriptions and submit usage events.</p>
   <button class="btn" onclick="navigate('customers')">Manage Customers</button>
  </div>
  <div class="panel">
   <h2>Billing Workflow</h2>
   <p class="sub">Customer   Pricing Plan   Subscription   Usage Events   Invoice</p>
   <button class="btn secondary" onclick="navigate('invoices')">Open Invoices</button>
  </div>
 </div>

 <div class="panel">
  <h2>System Information</h2>
  <p>Backend: <span class="pill">Connected</span></p>
  <p>Database: <span class="pill">PostgreSQL</span></p>
  <p class="sub">Statistics are retrieved from the MeterFlow API.</p>
 </div>`;
}
function stat(name,value,icon){return `<div class="card"><div class="card-icon"><i data-lucide="${icon}"></i></div><div class="card-label">${name}</div><div class="card-value">${Number(value||0).toLocaleString()}</div><div class="sub">Live database count</div></div>`}
function customerPage(){
 const rows=customers.map(c=>`<tr><td>#${c.id}</td><td><b>${esc(c.name)}</b></td><td>${esc(c.email)}</td><td><span class="pill">Registered</span></td></tr>`).join("");
 app.innerHTML=pageHead("Customers","Create and manage your billing customers.")+
 `<div class="grid-two"><div class="panel"><h2>Add New Customer</h2><form id="customer-form"><div class="field"><label>COMPANY / CUSTOMER NAME</label><input name="name" required placeholder="ABC Technologies"></div><div class="field"><label>EMAIL ADDRESS</label><input name="email" type="email" required placeholder="billing@example.com"></div><button class="btn">Create Customer</button></form></div><div class="panel"><h2>Customer Summary</h2><div class="card-value">${customers.length}</div><p class="sub">Registered customers in the database</p></div></div>
 <div class="panel"><div class="panel-head"><h2>All Customers</h2><span class="pill">${customers.length} records</span></div>${table(["ID","CUSTOMER","EMAIL","STATUS"],rows)}</div>`;
 document.getElementById("customer-form").onsubmit=async e=>{e.preventDefault();const f=new FormData(e.target);try{await api("/api/customers",{method:"POST",body:JSON.stringify({name:f.get("name"),email:f.get("email")})});toast("Customer created successfully");navigate("customers")}catch(x){toast(x.message)}};
}
function plansPage(){
 const rows=plans.map(p=>`<tr><td>#${p.id}</td><td><b>${esc(p.name)}</b></td><td>${esc(p.metric)}</td><td>${money(p.unitPrice,p.currency)}</td><td>${p.freeAllowance}</td><td>${esc(p.currency)}</td></tr>`).join("");
 app.innerHTML=pageHead("Pricing Plans","Create usage-based pricing plans for your customers.")+
 `<div class="panel"><h2>Create Pricing Plan</h2><form id="plan-form"><div class="form-grid"><div class="field"><label>PLAN NAME</label><input name="name" required placeholder="API Starter"></div><div class="field"><label>USAGE METRIC</label><input name="metric" required placeholder="api_call"></div><div class="field"><label>UNIT PRICE</label><input name="unitPrice" type="number" min="0" step="0.0001" required placeholder="0.50"></div><div class="field"><label>FREE ALLOWANCE</label><input name="freeAllowance" type="number" min="0" step="0.0001" required value="100"></div><div class="field"><label>CURRENCY</label><select name="currency"><option>BDT</option><option>USD</option><option>EUR</option></select></div></div><button class="btn">Create Pricing Plan</button></form></div>
 <div class="panel"><div class="panel-head"><h2>Available Pricing Plans</h2><span class="pill">${plans.length} plans</span></div>${table(["ID","PLAN","METRIC","UNIT PRICE","FREE ALLOWANCE","CURRENCY"],rows)}</div>`;
 document.getElementById("plan-form").onsubmit=async e=>{e.preventDefault();const f=new FormData(e.target);const body=Object.fromEntries(f.entries());body.unitPrice=Number(body.unitPrice);body.freeAllowance=Number(body.freeAllowance);try{await api("/api/plans",{method:"POST",body:JSON.stringify(body)});toast("Pricing plan created");navigate("plans")}catch(x){toast(x.message)}};
}
function subscriptionsPage(){
 app.innerHTML=pageHead("Subscriptions","Assign a pricing plan to a customer.")+
 `<div class="notice">A subscription can be created for an existing customer and pricing plan. Your current backend supports subscription creation; a subscription listing endpoint has not yet been added.</div><div class="panel"><h2>Create Subscription</h2><form id="sub-form">${selectCustomer()}<div class="field"><label>PRICING PLAN</label><select id="plan-select" required><option value="">Choose a plan</option>${plans.map(p=>`<option value="${p.id}">${esc(p.name)}   ${esc(p.metric)} (${money(p.unitPrice,p.currency)})</option>`).join("")}</select></div><button class="btn">Activate Subscription</button></form></div>`;
 document.getElementById("sub-form").onsubmit=async e=>{e.preventDefault();try{const r=await api("/api/subscriptions",{method:"POST",body:JSON.stringify({customerId:Number(document.getElementById("customer-select").value),planId:Number(document.getElementById("plan-select").value)})});toast(`Subscription #${r.id} activated`);e.target.reset()}catch(x){toast(x.message)}};
}
async function usagePage(){
 app.innerHTML=pageHead("Usage Events","Submit and inspect customer usage records.")+
 `<div class="grid-two"><div class="panel"><h2>Submit Usage Event</h2><form id="usage-form">${selectCustomer()}<div class="field"><label>METRIC</label><input name="metric" required placeholder="api_call"></div><div class="field"><label>QUANTITY</label><input name="quantity" type="number" min="0.0001" step="0.0001" required value="150"></div><div class="field"><label>EVENT TIMESTAMP</label><input name="timestamp" type="datetime-local" required></div><div class="field"><label>IDEMPOTENCY KEY</label><input name="idempotencyKey" required placeholder="UNIQUE-EVENT-001"></div><button class="btn">Submit Usage</button></form></div><div class="panel"><h2>Usage Records</h2><p class="sub">Choose a customer to retrieve their usage history.</p><button class="btn secondary" id="load-usage">Load Usage Events</button><div id="usage-results"></div></div></div>`;
 document.querySelector('[name="timestamp"]').value=new Date().toISOString().slice(0,16);
 document.getElementById("usage-form").onsubmit=async e=>{e.preventDefault();const f=new FormData(e.target);const body=[{customerId:Number(document.getElementById("customer-select").value),metric:f.get("metric"),quantity:Number(f.get("quantity")),timestamp:new Date(f.get("timestamp")).toISOString(),idempotencyKey:f.get("idempotencyKey")}];try{const r=await api("/api/usage-events",{method:"POST",body:JSON.stringify(body)});toast(`Accepted: ${r.accepted}, duplicates: ${r.duplicatesIgnored}`);e.target.reset()}catch(x){toast(x.message)}};
 document.getElementById("load-usage").onclick=async()=>{const id=document.getElementById("customer-select").value;if(!id)return toast("Select a customer first");try{const data=await api(`/api/usage-events/customer/${id}`);document.getElementById("usage-results").innerHTML=table(["ID","METRIC","QUANTITY","OCCURRED AT","BILLED"],data.map(x=>`<tr><td>${x.id}</td><td>${esc(x.metric)}</td><td>${x.quantity}</td><td>${esc(x.occurredAt)}</td><td>${x.billed?"Yes":"No"}</td></tr>`).join(""))}catch(x){toast(x.message)}};
}
async function invoicesPage(){
 app.innerHTML=pageHead("Invoice Management","Generate monthly invoices and inspect billing history.")+
 `<div class="panel"><h2>Generate Invoice</h2><form id="bill-form">${selectCustomer()}<div class="form-grid"><div class="field"><label>BILLING PERIOD</label><input id="period" type="month" required value="${new Date().toISOString().slice(0,7)}"></div><div class="field"><label>TAX RATE (0 TO 1)</label><input id="tax-rate" type="number" min="0" max="1" step="0.01" value="${getDefaultTaxRate()}" required></div></div><button class="btn">Generate Invoice</button> <button type="button" class="btn secondary" id="load-invoices">Load Invoice History</button></form></div><div id="invoice-results" class="panel"><h2>Invoice History</h2><p class="sub">Select a customer and load their invoices.</p></div>`;
 document.getElementById("bill-form").onsubmit=async e=>{e.preventDefault();const id=document.getElementById("customer-select").value;if(!id)return toast("Select a customer");try{const r=await api(`/api/billing/${id}`,{method:"POST",body:JSON.stringify({periodKey:document.getElementById("period").value,taxRate:Number(document.getElementById("tax-rate").value)})});toast(`Invoice #${r.id} generated. Total: ${money(r.total,r.currency)}`);loadInvoices()}catch(x){toast(x.message)}};
 document.getElementById("load-invoices").onclick=loadInvoices;
 async function loadInvoices(){const id=document.getElementById("customer-select").value;if(!id)return toast("Select a customer");try{const data=await api(`/api/invoices/customer/${id}`);window.meterFlowInvoices=data;document.getElementById("invoice-results").innerHTML=`<h2>Invoice History</h2>${table(["INVOICE","PERIOD","SUBTOTAL","TAX","TOTAL","STATUS","CREATED","PDF"],data.map(x=>`<tr><td>#${x.id}</td><td>${esc(x.periodKey)}</td><td>${money(x.subtotal,x.currency)}</td><td>${money(x.tax,x.currency)}</td><td><b>${money(x.total,x.currency)}</b></td><td><span class="pill">${esc(x.status)}</span></td><td>${esc(x.createdAt)}</td><td><button class="btn secondary" onclick="downloadInvoicePDF(${x.id})">Download PDF</button></td></tr>`).join(""))}`}catch(x){toast(x.message)}}
}

// ===== METERFLOW ANALYTICS =====
async function analyticsPage() {
    const a = await api("/api/analytics/revenue");

    const currencies = a.currencies || [];
    const monthly = a.monthlyRevenue || [];
    const customersData = a.customerRevenue || [];

    const cards = currencies.map(c => `
        <div class="card">
            <div class="card-label">GENERATED REVENUE</div>
            <div class="card-value">${money(c.totalRevenue,c.currency)}</div>
            <div class="sub">${c.invoiceCount} invoices</div>
        </div>
        <div class="card">
            <div class="card-label">AVERAGE INVOICE</div>
            <div class="card-value">${money(c.averageInvoice,c.currency)}</div>
            <div class="sub">${esc(c.currency)} per invoice</div>
        </div>
    `).join("");

    const selectedCurrency = currencies[0]?.currency;
    const filtered = monthly.filter(x => x.currency === selectedCurrency);
    const max = Math.max(1,...filtered.map(x => Number(x.revenue)));

    const bars = filtered.map(x => `
        <div class="mf-bar-item">
            <div class="mf-bar-value">${money(x.revenue,x.currency)}</div>
            <div class="mf-bar-track">
                <div class="mf-bar" style="height:${Math.max(3,Number(x.revenue)/max*100)}%"></div>
            </div>
            <small>${esc(x.period)}</small>
        </div>
    `).join("");

    const rows = customersData.map(x => `
        <tr>
            <td><b>${esc(x.customer)}</b></td>
            <td>${esc(x.currency)}</td>
            <td><b>${money(x.revenue,x.currency)}</b></td>
        </tr>
    `).join("");

    app.innerHTML =
        pageHead("Analytics","Understand your billing and revenue performance.") +
        `<div class="cards">
            <div class="card">
                <div class="card-label">CURRENCIES</div>
                <div class="card-value">${currencies.length}</div>
                <div class="sub">Revenue categories</div>
            </div>
            ${cards || '<div class="card">No revenue data available.</div>'}
        </div>
        <div class="panel">
            <div class="panel-head">
                <h2>Monthly Revenue Trend</h2>
                <span class="pill">Live API Data</span>
            </div>
            <p class="sub">${selectedCurrency ? "Currency: "+esc(selectedCurrency) : "No revenue available"}</p>
            <div class="mf-chart">${bars || '<p class="sub">No monthly revenue records found.</p>'}</div>
        </div>
        <div class="panel">
            <h2>Revenue by Customer</h2>
            ${table(["CUSTOMER","CURRENCY","GENERATED REVENUE"],rows)}
        </div>
        <div class="notice">
            Revenue represents generated invoice amounts, not confirmed payments.
        </div>`;
}

// ===== METERFLOW NOTIFICATIONS =====
async function notificationsPage() {
    app.innerHTML = pageHead("Notifications","Review customer billing and invoice activity.") +
        `<div class="panel">
            <h2>Customer Billing Activity</h2>
            <p class="sub">Select a customer to inspect their actual invoice records.</p>
            ${selectCustomer()}
            <button class="btn" id="load-notifications">Load Notifications</button>
            <div id="notification-results" style="margin-top:20px"></div>
        </div>`;

    document.getElementById("load-notifications").onclick = async () => {
        const id = document.getElementById("customer-select").value;
        if (!id) return toast("Select a customer first");

        const result = document.getElementById("notification-results");
        result.innerHTML = '<p class="sub">Loading billing activity...</p>';

        try {
            const records = await api(`/api/invoices/customer/${id}`);

            if (!records.length) {
                result.innerHTML = '<p class="sub">No invoice activity found for this customer.</p>';
                return;
            }

            result.innerHTML = records.map(x => `
                <div class="mf-notice-item">
                    <div class="mf-notice-icon"><i data-lucide="receipt"></i></div>
                    <div style="flex:1">
                        <b>Invoice #${x.id}</b>
                        <p class="sub">Billing period: ${esc(x.periodKey)}</p>
                        <p class="sub">Amount: ${money(x.total,x.currency)}</p>
                        <small>${esc(x.createdAt || "")}</small>
                    </div>
                    <span class="pill">${esc(x.status)}</span>
                </div>
            `).join("");

            if (window.lucide) window.lucide.createIcons();

        } catch (e) {
            result.innerHTML = `<p class="sub">${esc(e.message)}</p>`;
        }
    };
}

// ===== METERFLOW SETTINGS =====
function getDefaultTaxRate() {
    const value = Number(localStorage.getItem("meterflow-tax-rate"));
    return Number.isFinite(value) && value >= 0 && value <= 1 ? value : 0.05;
}

function settingsPage() {
    const tax = getDefaultTaxRate();
    const compact = localStorage.getItem("meterflow-compact") === "true";

    app.innerHTML =
        pageHead("Settings","Manage your MeterFlow interface preferences.") +
        `<div class="grid-two">
            <div class="panel">
                <h2>Billing Preferences</h2>
                <form id="settings-form">
                    <div class="field">
                        <label>DEFAULT TAX RATE</label>
                        <input id="settings-tax" type="number" min="0" max="1" step="0.01" value="${tax}" required>
                        <p class="sub">Enter tax as a decimal. Example: 0.05 = 5%.</p>
                    </div>
                    <button class="btn">Save Preferences</button>
                </form>
            </div>
            <div class="panel">
                <h2>Interface Preferences</h2>
                <label style="display:flex;align-items:center;gap:10px;margin:18px 0">
                    <input type="checkbox" id="compact-setting" style="width:auto" ${compact ? "checked" : ""}>
                    Compact interface
                </label>
                <p class="sub">Choose a more compact or spacious display.</p>
            </div>
        </div>
        <div class="panel">
            <h2>System Information</h2>
            <p>Application: <b>MeterFlow</b></p>
            <p>Version: <b>1.0</b></p>
            <p>Database: <span class="pill">PostgreSQL</span></p>
            <p>Theme: <span class="pill">Light</span></p>
            <p class="sub">These preferences are stored in this browser. Account-level settings are not modified.</p>
        </div>`;

    document.getElementById("settings-form").onsubmit = e => {
        e.preventDefault();
        const value = Number(document.getElementById("settings-tax").value);
        if (!Number.isFinite(value) || value < 0 || value > 1) {
            return toast("Enter a tax rate between 0 and 1");
        }
        localStorage.setItem("meterflow-tax-rate",String(value));
        toast("Billing preferences saved");
    };

    document.getElementById("compact-setting").onchange = e => {
        localStorage.setItem("meterflow-compact",String(e.target.checked));
        document.body.classList.toggle("mf-compact",e.target.checked);
        toast("Interface preference updated");
    };

    document.body.classList.toggle("mf-compact",compact);
}

// ===== END NEW PAGES =====
document.querySelectorAll(".nav").forEach(b=>b.addEventListener("click",()=>navigate(b.dataset.page)));
navigate("dashboard");
// ===== METERFLOW PROFESSIONAL PDF INVOICE =====
function downloadInvoicePDF(invoiceId) {
    const invoice = window.meterFlowInvoices?.find(
        x => Number(x.id) === Number(invoiceId)
    );

    if (!invoice) {
        toast("Invoice data not found");
        return;
    }

    if (!window.jspdf || !window.jspdf.jsPDF) {
        toast("PDF library not loaded. Refresh the page.");
        return;
    }

    const { jsPDF } = window.jspdf;
    const doc = new jsPDF();

    const moneyText = value =>
        Number(value || 0).toFixed(2) + " " + invoice.currency;

    doc.setFillColor(20, 35, 65);
    doc.rect(0, 0, 210, 43, "F");

    doc.setTextColor(255, 255, 255);
    doc.setFontSize(25);
    doc.setFont("helvetica", "bold");
    doc.text("METERFLOW", 18, 22);

    doc.setFontSize(10);
    doc.setFont("helvetica", "normal");
    doc.text("USAGE-BASED BILLING PLATFORM", 18, 30);

    doc.setFontSize(21);
    doc.text("INVOICE", 155, 23);

    doc.setTextColor(35, 45, 60);
    doc.setFontSize(11);

    doc.text("Invoice Number: #" + invoice.id, 18, 60);
    doc.text("Billing Period: " + invoice.periodKey, 18, 69);
    doc.text("Customer ID: " + invoice.customerId, 18, 78);

    doc.setDrawColor(210, 215, 225);
    doc.line(18, 89, 192, 89);

    doc.setFont("helvetica", "bold");
    doc.text("DESCRIPTION", 20, 103);
    doc.text("AMOUNT", 190, 103, { align: "right" });

    doc.setFont("helvetica", "normal");
    doc.text("Usage Charges", 20, 119);
    doc.text(moneyText(invoice.subtotal), 190, 119, { align: "right" });

    doc.text("Tax", 20, 134);
    doc.text(moneyText(invoice.tax), 190, 134, { align: "right" });

    doc.line(18, 146, 192, 146);

    doc.setFont("helvetica", "bold");
    doc.setFontSize(15);
    doc.text("TOTAL", 20, 163);
    doc.text(moneyText(invoice.total), 190, 163, { align: "right" });

    doc.setFontSize(10);
    doc.setFont("helvetica", "normal");
    doc.text("Status: " + invoice.status, 20, 181);

    doc.setTextColor(110, 120, 135);
    doc.text("Thank you for choosing MeterFlow.", 105, 260, {
        align: "center"
    });

    doc.text("Computer-generated invoice.", 105, 268, {
        align: "center"
    });

    doc.save("MeterFlow-Invoice-" + invoice.id + ".pdf");

    toast("Invoice PDF downloaded successfully");
}
// ===== END PDF INVOICE =====






