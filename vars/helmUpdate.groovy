def call(Map config = [:]) {
    def helmRepoUrl   = config.helmRepoUrl   ?: error("helmRepoUrl is required")
    def credentialsId = config.credentialsId ?: 'github-cred'
    def valuesFile    = config.valuesFile    ?: 'todo/values.yaml'
    def branch        = config.branch        ?: 'main'
    def commitMessage = config.commitMessage ?: "chore: update image tags [skip ci]"
    def imageTags     = config.imageTags     ?: [:]

    if (imageTags.isEmpty()) {
        error "helmUpdate Error: 'imageTags' map is empty."
    }

    withCredentials([
        usernamePassword(
            credentialsId: credentialsId,
            usernameVariable: 'GIT_USER',
            passwordVariable: 'GIT_PASS'
        )
    ]) {

        sh """
            set -eu

            echo "Cloning Helm GitOps repository..."
            rm -rf helm-repo
            
            # यहाँ हमने URL बनाया है: https://username:password@github.com/...
            # इससे 'Port number' वाला एरर नहीं आएगा
            git clone "https://\${GIT_USER}:\${GIT_PASS}@github.com/Zulkar91/three-tier-helm.git" helm-repo || \
            git clone "https://\${GIT_USER}:\${GIT_PASS}@github.com/Zulkar91/three-tier-helm.git" helm-repo
            
            cd helm-repo

            echo "Updating Helm values in ${valuesFile}..."
        """

        // Groovy के लूप से sed कमांड चलाएं
        imageTags.each { component, tag ->
            sh """
                cd helm-repo
                sed -i "/^  ${component}:/,/^  [a-zA-Z]/ s|tag:.*|tag: \\"${tag}\\"|" ${valuesFile}
            """
        }

        sh """
            cd helm-repo
            echo "Updated Helm values:"
            cat ${valuesFile}

            git config user.email "\${GIT_USER}"
            git config user.name "\${GIT_USER}"

            git add ${valuesFile}

            if git diff --cached --quiet; then
                echo "No Helm changes detected."
            else
                git commit -m "${commitMessage}"
                git push origin ${branch}
                echo "Helm GitOps repository updated successfully."
            fi
        """
    }
}
