pipeline{
    agent any

    stages{
        stage('Trivy FS Scan') {
            steps {
                sh 'trivy fs --severity HIGH,CRITICAL --exit-code 1 .'
            }

            post {
                // always { archiveArtifacts artifacts: 'trivy-fs-report.json', allowEmptyArchive: true }
            }
        }
    }
}