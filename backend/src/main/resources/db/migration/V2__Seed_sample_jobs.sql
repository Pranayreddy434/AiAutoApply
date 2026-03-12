-- V2__Seed_sample_jobs.sql
-- Sample job data for development/testing

INSERT INTO jobs (title, company, description, required_skills, job_url, source, location, salary_range, employment_type, is_remote, posted_date, is_active) VALUES

('Senior Java Developer', 'TechCorp Solutions', 
'We are looking for an experienced Java developer to join our backend team. You will build scalable microservices using Spring Boot, work with PostgreSQL databases, and collaborate with cross-functional teams.',
'Java, Spring Boot, Microservices, PostgreSQL, Docker, Kubernetes, REST APIs',
'https://techcorp.com/jobs/senior-java-dev', 'COMPANY_CAREER', 'Bangalore, India', '₹20-35 LPA', 'FULL_TIME', false, NOW() - INTERVAL '2 days', true),

('Full Stack Developer - Angular & Spring Boot', 'InnovateTech', 
'Join our product team to build enterprise-grade web applications. You will work on Angular 17 frontend and Spring Boot backend, with strong emphasis on clean code and CI/CD practices.',
'Angular, TypeScript, Java, Spring Boot, PostgreSQL, AWS, Git, CI/CD',
'https://innovatetech.com/careers/fullstack', 'LINKEDIN', 'Hyderabad, India', '₹15-28 LPA', 'FULL_TIME', true, NOW() - INTERVAL '1 day', true),

('Machine Learning Engineer', 'AI Innovations Ltd', 
'Join our ML team to build and deploy production machine learning models. You will work on NLP, recommendation systems, and model optimization.',
'Python, TensorFlow, PyTorch, Scikit-learn, Docker, AWS SageMaker, SQL, MLOps',
'https://aiinnovations.com/jobs/ml-engineer', 'INDEED', 'Remote', '₹25-45 LPA', 'FULL_TIME', true, NOW() - INTERVAL '3 days', true),

('DevOps Engineer', 'CloudBase Systems', 
'We need a skilled DevOps engineer to manage our cloud infrastructure, implement CI/CD pipelines, and ensure high availability of our services.',
'AWS, Kubernetes, Docker, Terraform, Jenkins, GitHub Actions, Linux, Monitoring',
'https://cloudbase.com/devops-engineer', 'NAUKRI', 'Pune, India', '₹18-32 LPA', 'FULL_TIME', false, NOW() - INTERVAL '5 days', true),

('React Frontend Developer', 'StartupXYZ', 
'Build beautiful user interfaces for our SaaS platform. You will work with React, TypeScript, and modern state management libraries.',
'React, TypeScript, Redux, Tailwind CSS, Node.js, REST APIs, Git',
'https://startupxyz.com/jobs/react-dev', 'LINKEDIN', 'Delhi, India', '₹12-22 LPA', 'FULL_TIME', true, NOW() - INTERVAL '1 day', true),

('Python Backend Developer', 'DataDriven Co', 
'Build data processing pipelines and APIs using Python. Experience with FastAPI or Django and PostgreSQL is required.',
'Python, FastAPI, Django, PostgreSQL, Redis, Celery, Docker, REST APIs',
'https://datadriven.co/backend-python', 'INDEED', 'Mumbai, India', '₹14-25 LPA', 'FULL_TIME', false, NOW() - INTERVAL '4 days', true),

('Cloud Solutions Architect', 'MegaCorp Tech', 
'Design and implement cloud architectures for enterprise clients. Strong experience with AWS or Azure required.',
'AWS, Azure, Architecture, Terraform, Security, Cost Optimization, Kubernetes',
'https://megacorp.com/cloud-architect', 'COMPANY_CAREER', 'Chennai, India', '₹35-60 LPA', 'FULL_TIME', true, NOW() - INTERVAL '7 days', true),

('Android Developer', 'MobileFirst Apps', 
'Develop high-quality Android applications for millions of users. Experience with Kotlin and Jetpack Compose is a plus.',
'Android, Kotlin, Java, Jetpack Compose, REST APIs, Firebase, Git, Clean Architecture',
'https://mobilefirst.in/android-developer', 'NAUKRI', 'Bangalore, India', '₹12-20 LPA', 'FULL_TIME', false, NOW() - INTERVAL '2 days', true),

('Data Engineer', 'Analytics Hub', 
'Build and maintain data pipelines, data warehouses, and ETL processes for our analytics platform.',
'Python, Apache Spark, Airflow, Kafka, PostgreSQL, Snowflake, dbt, AWS',
'https://analyticshub.io/data-engineer', 'LINKEDIN', 'Remote', '₹20-38 LPA', 'FULL_TIME', true, NOW() - INTERVAL '6 days', true),

('UI/UX Developer', 'DesignFirst Studio', 
'Create stunning user experiences combining design skills with frontend development. Collaborate with designers and product managers.',
'Figma, React, CSS3, JavaScript, HTML5, Accessibility, User Research, Prototyping',
'https://designfirst.studio/jobs/ui-ux', 'GLASSDOOR', 'Hyderabad, India', '₹10-20 LPA', 'FULL_TIME', true, NOW() - INTERVAL '3 days', true);
