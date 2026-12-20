pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
    }

    stages {
        stage('Checkout + Validate') {
            steps {
                sh 'test -f .env.example'
                sh 'test -f infra/compose/docker-compose.yml'
                sh 'test -f infra/nginx/nginx.conf'
                sh 'test -f infra/compose/postgres/init-schemas.sql'
                sh 'echo "M0 repository layout validated."'
            }
        }

        stage('Test') {
            steps {
                echo 'Placeholder: Java unit/integration (Testcontainers) and Next.js tests start in M1.'
            }
        }

        stage('Quality (SonarQube)') {
            steps {
                echo 'Placeholder: SonarQube quality gate configured in M7.'
            }
        }

        stage('Package / Scan (Trivy)') {
            steps {
                echo 'Placeholder: Multi-stage Docker build + Trivy scan configured in M7.'
            }
        }

        stage('Publish + GitOps (ArgoCD)') {
            steps {
                echo 'Placeholder: Immutable image publish + Helm/ArgoCD sync configured in M7.'
            }
        }
    }

    post {
        failure {
            echo 'Pipeline failed — promotion stopped.'
        }
    }
}