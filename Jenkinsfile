pipeline{
    agent any

    environment {
        SONAR_IP = 'sonarqube'
    }

    stages{
        stage('Trivy FS Scan') {
            steps {
                sh 'trivy fs --severity HIGH,CRITICAL --exit-code 1 .'
            }
        }

        stage('Build & Sonar') {
            steps {
                withCredentials([string(credentialsId: 'sonar-token', variable: 'SONAR_TOKEN')]) {
                    sh 'mvn clean verify sonar:sonar \
                     -Dsonar.projectKey=devsecops-project \
                     -Dsonar.host.url=http://${SONAR_IP}:9000 \
                     -Dsonar.login=${SONAR_TOKEN} \
                     -Dsonar.qualitygate.wait=true'
                }
            }
        }
    }
}