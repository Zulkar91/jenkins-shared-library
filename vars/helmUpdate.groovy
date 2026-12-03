def call(Map config = [:]) {
    // 1. कॉन्फ़िगरेशन से वैल्यूज लें (डिफ़ॉल्ट वैल्यूज के साथ)
    def helmRepoUrl   = config.helmRepoUrl   ?: error("helmRepoUrl is required")
    def credentialsId = config.credentialsId ?: 'github-cred'
    def valuesFile    = config.valuesFile    ?: 'todo/values.yaml'
    def branch        = config.branch        ?: 'main'
    def commitMessage = config.commitMessage ?: "chore: update image tags [skip ci]"
    def imageTags     = config.imageTags     ?: [:] // Map जैसे [ frontend: '1', backend: '2' ]

    if (imageTags.isEmpty()) {
        error "helmUpdate Error: 'imageTags' map is empty. Please provide component tags."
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

            # Git authentication through askpass.
            cat > "\$WORKSPACE/.git-askpass.sh" <<'EOF'
#!/bin/sh
case "\$1" in
    *Username*) printf '%s\\n' "\$GIT_USER" ;;
    *Password*) printf '%s\\n' "\$GIT_PASS" ;;
    *) exit 1 ;;
esac
EOF

            chmod 700 "\$WORKSPACE/.git-askpass.sh"
            trap 'rm -f "\$WORKSPACE/.git-askpass.sh"' EXIT

            export GIT_ASKPASS="\$WORKSPACE/.git-askpass.sh"
            export GIT_TERMINAL_PROMPT=0

            # Clone Helm repository (अगर फोल्डर पहले से है तो डिलीट करें)
            rm -rf helm-repo
            git clone "${helmRepoUrl}" helm-repo

            cd helm-repo

            echo "Updating Helm values in ${valuesFile}..."
        """

        // 2. हर कंपोनेंट के लिए 'sed' कमांड चलाएं (Groovy लूप के जरिए)
        imageTags.each { component, tag ->
            sh """
                # Update ${component} image tag
                sed -i "/^  ${component}:/,/^  [a-zA-Z]/ s|tag:.*|tag: \\"${tag}\\"|" ${valuesFile}
            """
        }

        sh """
            echo "Updated Helm values:"
            cat ${valuesFile}

            # Git configuration
            git config user.email "\${GIT_USER}@users.noreply.github.com"
            git config user.name "\${GIT_USER}"

            # Commit changes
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
