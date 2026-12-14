# Microsoft Fabric – od zera do bohatera: Curriculum

Third course in the Masterclass app. Folder: `courses/fabric/`, files `m01.json` … `m12.json`,
module ids `f01` … `f12`, lesson ids `f01-l1` …, question ids `f01-l1-q1`, checkpoint `f01-cp-q1`.
Format: see `CONTENT_SCHEMA.md` (same schema as the other courses, including the `code` block).

12 modules × 6 lessons = 72 daily lessons (~30 min each). Each module ends with a 15-question checkpoint.

## Learner and goal
- An experienced **Power BI developer**: fluent in Power BI Desktop and Service, DAX, Power Query (M), data modelling
  (star schema), Import vs DirectQuery, RLS, workspaces, gateways, dataflows (Gen1), basic SQL.
- New to Microsoft Fabric. Wants to understand Fabric end to end: OneLake, Lakehouse, Warehouse, Data Factory,
  Spark notebooks, Real-Time Intelligence, Direct Lake, governance, capacities and cost, CI/CD, Copilot and AI.
- Always connect new ideas to what a Power BI developer already knows ("to jak Dataflow Gen1, tylko…",
  "Direct Lake to coś pomiędzy Import a DirectQuery").

## Language rules (important)
- Write **in Polish**: natural, warm, clear Polish, second person singular ("ty"). Correct Polish grammar, diacritics (ą, ć, ę, ł, ń, ó, ś, ź, ż) and typography.
- **Do not translate Fabric / Power BI / Azure product, item, feature and UI names, or established technical terms.** Keep them in English and put them in
  double quotes in running text, e.g. "Lakehouse", "OneLake", "shortcut", "Direct Lake", "semantic model", "workspace", "capacity",
  "Dataflow Gen2", "pipeline", "notebook", "Eventhouse", "SQL analytics endpoint", "Copy job", "Capacity Units (CU)", "throttling".
  Polish inflection goes outside the quotes when needed: "Lakehouse'a", w "workspace'ie" – or better, rephrase so the term stays in nominative:
  "w elemencie "Lakehouse"", "w obszarze "workspace"". Prefer readable sentences over heavy inflection.
- Inside `code`-formatted spans (backticks), diagram labels, table cells, flashcard fronts and glossary term names, quotes are not needed.
- Glossary `terms`: the `term` is the English name (e.g. "Direct Lake"); the `definition` is in Polish.
- Questions, explanations, callouts, recaps – all in Polish. UI labels quoted exactly as they appear in the English Fabric UI.

## Content rules (in addition to CONTENT_SCHEMA.md)
- Concepts, mental models, architecture and practical decision-making first. Short `code` blocks are allowed where they help
  a BI developer: T-SQL, DAX, M (Power Query), Spark SQL, PySpark, KQL; ≤ 20 lines, at most 3 per lesson, `language` set accordingly
  (`sql`, `dax`, `m`, `python`, `kql`). Explain every snippet in Polish.
- Be accurate and current as of December 2026. Fabric changes monthly: verify names and status (GA vs preview) on Microsoft Learn and
  the Microsoft Fabric blog. Use current names (e.g. "Fabric data agent", formerly "AI skill"; "Activator", formerly "Data Activator";
  "OneLake catalog", formerly "OneLake data hub"; Power BI "semantic model", formerly "dataset"; "Datamart" being retired). When a feature
  is in preview, say so. When unsure, be general rather than wrong.
- Use the "In the wild" `jargon` callout for how people really talk in Fabric projects ("zrób shortcut zamiast kopiować",
  "Direct Lake spadł do DirectQuery", "capacity jest throttlowana", "medalion: bronze, silver, gold").
- Resources: free, real, verified URLs. Prefer Microsoft Learn (learn.microsoft.com/fabric, training paths for DP-600 and DP-700),
  the Microsoft Fabric blog, Fabric community, Guy in a Cube (YouTube), SQLBI (Marco Russo & Alberto Ferrari), Data Mozart (Nikola Ilic),
  Chris Webb's BI blog, Tales from the Field, Fabric documentation on GitHub. Polish resources are welcome if they are good and verified.

## Modules

| # | id | Module | Icon | Color | Lessons |
|---|----|--------|------|-------|---------|
| 1 | f01 | Fabric: the big picture | 🧭 | #0EA5E9 | 1 What Fabric is and why Microsoft built it (SaaS, one platform, from Power BI Premium and Synapse to Fabric) · 2 Tenant, "capacity", "workspace", "item": how Fabric is organised · 3 The workloads (experiences) tour: Data Factory, Data Engineering, Data Warehouse, Data Science, Real-Time Intelligence, Power BI, Databases, Industry solutions · 4 Licensing and SKUs: F SKUs, trial, Pro/PPU vs capacity, who needs which licence · 5 Fabric for a Power BI developer: what changes in your daily work, what stays the same · 6 The Fabric jargon map and the modern data stack (lake, warehouse, lakehouse, Delta, medallion) |
| 2 | f02 | OneLake: one lake for everything | 💧 | #06B6D4 | 1 OneLake: "OneDrive for data", one per tenant, hierarchy tenant → workspace → item · 2 Delta Lake and Parquet: why open format matters, transactions, time travel, V-Order · 3 "Shortcuts": ADLS Gen2, S3, GCS, Dataverse, other workspaces – zero-copy · 4 "Mirroring": Azure SQL, Snowflake, Cosmos DB, open mirroring – near real-time replicas · 5 Working with OneLake: OneLake file explorer, ADLS APIs, "OneLake catalog", endorsement · 6 OneLake security basics and data access patterns (preview vs GA status, how it interacts with workspace roles) |
| 3 | f03 | The Lakehouse | 🏠 | #22C55E | 1 What a "Lakehouse" is: "Files" vs "Tables", managed vs unmanaged, the "SQL analytics endpoint" · 2 Loading data into a Lakehouse: upload, "Dataflow Gen2", "pipeline", notebook, "Copy job" – choosing · 3 Delta tables in practice: schema, partitioning, V-Order, OPTIMIZE, VACUUM, table maintenance · 4 Medallion architecture: bronze, silver, gold – what goes where, one or many Lakehouses, schemas · 5 The "SQL analytics endpoint": read-only T-SQL, views, sync lag, what it can't do · 6 Lakehouse design patterns for BI: star schema in gold, naming, workspace layout |
| 4 | f04 | The Fabric Data Warehouse | 🏛️ | #6366F1 | 1 "Warehouse" vs "Lakehouse": T-SQL read-write, when to choose which (decision guide) · 2 Building a Warehouse: tables, COPY INTO, CTAS, INSERT…SELECT, stored procedures · 3 Cross-database queries, three-part names, combining Warehouse and Lakehouse data · 4 Special powers: zero-copy table clone, time travel, snapshots, statistics and performance · 5 Security in the Warehouse: object-level, row-level, column-level, dynamic data masking · 6 Migrating from Synapse dedicated pools / SQL Server and "SQL database in Fabric" (operational DB) – where each fits |
| 5 | f05 | Data Factory: getting data in | 🏭 | #F59E0B | 1 Data Factory in Fabric: "pipelines", "Dataflow Gen2", "Copy job", "Mirroring" – the decision map · 2 "Dataflow Gen2" for Power Query experts: destinations, staging, Fast Copy, Gen1 vs Gen2, CI/CD versions · 3 "Pipelines": activities, Copy activity, parameters, expressions, control flow, schedules · 4 Connectivity: on-premises data gateway, VNet data gateway, connections, credentials · 5 Incremental loading and orchestration patterns: watermark, metadata-driven pipelines, notebooks in pipelines · 6 Monitoring and troubleshooting: "Monitor hub", run history, failures, retries, alerts |
| 6 | f06 | Spark & notebooks for BI developers | ⚡ | #EF4444 | 1 Why Spark: distributed processing in plain words, when a notebook beats Power Query · 2 Notebooks in Fabric: cells, languages (PySpark, Spark SQL), default Lakehouse, sessions, starter pools · 3 Reading and writing Delta tables with Spark SQL and PySpark (with short, explained snippets) · 4 Data transformation patterns: joins, aggregations, deduplication, SCD type 2, MERGE · 5 Environments, libraries, Spark job definitions, high concurrency, performance basics · 6 "Semantic link" (SemPy): reading semantic models and DAX from notebooks, Fabric notebooks for Power BI automation |
| 7 | f07 | Real-Time Intelligence | ⏱️ | #A855F7 | 1 Real-Time Intelligence: streaming vs batch, "Real-Time hub", where it fits · 2 "Eventstream": sources, transformations, destinations · 3 "Eventhouse" and KQL database: time-series data at scale · 4 KQL for SQL/DAX people: the pipe mindset, where/summarize/render with short examples · 5 "Real-Time Dashboard" vs Power BI report, "Activator" (alerts and actions) · 6 Real-time patterns: IoT, logs, clickstream; OneLake availability of Eventhouse data |
| 8 | f08 | Power BI in Fabric: Direct Lake | 📊 | #EAB308 | 1 Storage modes revisited: Import, DirectQuery, Dual, composite – and the new kid "Direct Lake" · 2 How "Direct Lake" works: transcoding, framing, column loading, guardrails per SKU · 3 "DirectQuery fallback": when and why it happens, how to detect and avoid it; Direct Lake on SQL vs Direct Lake on OneLake · 4 Designing semantic models on Fabric data: star schema in gold, calculated columns, relationships, performance · 5 Default vs custom "semantic models", editing in the web, "TMDL" view, Power BI Desktop live editing · 6 Reports at scale: "Copilot" in Power BI, report best practices on Fabric, choosing Import vs Direct Lake in real projects |
| 9 | f09 | DevOps: Git, deployment and CI/CD | 🔁 | #14B8A6 | 1 Why ALM matters in Fabric: from .pbix files to items as code ("PBIP", "TMDL", "PBIR") · 2 "Git integration": Azure DevOps / GitHub, branching, workspace sync, conflicts · 3 "Deployment pipelines": dev → test → prod, deployment rules, parameters · 4 Automation: Fabric REST APIs, fabric-cicd, Fabric CLI, service principals · 5 Workspace strategy: per domain, per environment, per layer; "variable libraries" · 6 A team workflow end to end: feature branch, review, deploy, rollback |
| 10 | f10 | Security & governance | 🛡️ | #64748B | 1 Layers of security: tenant settings, "workspace" roles, item permissions, sharing · 2 Data-level security: RLS/OLS in semantic models vs Warehouse vs OneLake security; where to enforce what · 3 "Domains", endorsement (Promoted, Certified, Master data), "OneLake catalog" · 4 Microsoft Purview: sensitivity labels, data loss prevention, lineage, the "Purview hub" · 5 Admin portal and monitoring: tenant settings, audit logs, "Admin monitoring workspace" · 6 Governance playbook: centralised vs self-service, centre of excellence, naming conventions |
| 11 | f11 | Capacity, performance and cost | 💰 | #F97316 | 1 "Capacity Units (CU)": how compute is measured and shared across workloads · 2 Smoothing, bursting, "throttling" and carry-forward – why reports slow down at 10 am · 3 The "Fabric Capacity Metrics" app: reading it like a pro · 4 Sizing and cost: F SKUs, pay-as-you-go vs reservation, pause/resume, storage costs, OneLake caching · 5 Performance tuning across workloads: Delta optimisation, Warehouse, Direct Lake, Spark, Dataflow Gen2 · 6 Surge protection, workspace-level capacity assignment, multi-capacity strategy |
| 12 | f12 | AI, architecture and graduation | 🏆 | #EC4899 | 1 "Copilot" across Fabric: Power BI, notebooks, Data Factory, SQL – what it can and can't do · 2 "Fabric data agents" and AI functions: talking to your data, grounding, limits · 3 Data Science in Fabric briefly: ML models, experiments, MLflow, Azure AI integration · 4 Reference architectures: modern BI on Fabric, lakehouse vs warehouse-centric, hybrid with Databricks/Snowflake · 5 Migration stories: Power BI Premium → Fabric, Synapse → Fabric, Gen1 dataflows → Gen2; common mistakes · 6 Graduation: design review of an end-to-end Fabric solution for a retail company, DP-600/DP-700 certification map, the complete jargon map |
