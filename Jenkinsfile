pipeline{
    agent any

    stages{
        stage('Trivy FS Scan') {
            steps {
                catchError(buildResult: 'UNSTABLE', stageResult: 'FAILURE') {
                    sh 'trivy fs --skip-version-check --scanners vuln,secret --severity HIGH,CRITICAL --exit-code 1 --format json --output trivy-fs-report.json .'
                }
            }
    
            post {
                always { archiveArtifacts artifacts: 'trivy-fs-report.json', allowEmptyArchive: true }
            }
            }
    }
}