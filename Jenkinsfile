pipeline{
    agent any

    tools {
        maven 'maven3'
    }

    environment {
        SONAR_IP = 'sonarqube'
        IMAGE = 'mahmoudgala1/java-demo'
        TAG = "${BUILD_NUMBER}"
    }

    stages{
        stage('Trivy FS Scan') {
            steps {
                sh 'trivy fs --exit-code 1 --severity HIGH,CRITICAL .'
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

        stage('Build') {
            steps {
                sh '''
                    export DOCKER_BUILDKIT=0
                    docker build --platform linux/amd64 \
                        -t "$IMAGE:$TAG" \
                        -t "$IMAGE:latest" .
                '''
            }
        }

        stage('Trivy Image Scan') {
            steps {
                sh 'trivy image --exit-code 1 --severity HIGH,CRITICAL "$IMAGE:$TAG"'
            }
        }

        // stage('Push') {
        //     steps {
        //         withCredentials([usernamePassword(credentialsId: 'dockerhub-token', passwordVariable: 'DOCKERHUB_PWD', usernameVariable: 'DOCKERHUB_USER')]) {
        //             sh '''
        //                 echo "$DOCKERHUB_PWD" | docker login -u "$DOCKERHUB_USER" --password-stdin
        //                 docker push "$IMAGE:$TAG"
        //                 docker push "$IMAGE:latest"
        //                 docker logout
        //             '''
        //         }
        //     }
        // }
    }
}
