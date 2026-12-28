# TP 17 DevOps — Microservices Spring Boot sur Kubernetes

Le namespace `microservices-lab` regroupe trois API Java 17. Chaque Deployment démarre avec deux Pods. Les Services ClusterIP fournissent des noms DNS stables. Le service de commandes interroge les utilisateurs et le catalogue avant d’enregistrer une commande.

| Service | Adresse interne | Tags GHCR |
| --- | --- | --- |
| user-service | http://user-service:8081/users | 1.0 et 1.1 |
| product-service | http://product-service:8082/products | 1.0 |
| order-service | http://order-service:8083/orders | 1.0 |

Les images sont sous `ghcr.io/ilhamayouchi/tp17devops/`. Les URL internes proviennent de la [ConfigMap](k8s-manifests/config.yaml). Les sondes Actuator contrôlent le démarrage, la disponibilité et la vitalité. Chaque conteneur dispose au maximum de 1 CPU et 512 Mio de mémoire.

## Reproduire le TP

Le [workflow GitHub Actions](.github/workflows/kubernetes.yml) compile avec `mvn clean package`, teste les images Docker avant publication et démarre Minikube. Dans Actions, choisir **Microservices Kubernetes** puis **Run workflow** pour le relancer avec les droits de publication.

Pour utiliser les images déjà publiées sur un cluster de test, ouvrir Bash et se connecter à GHCR avec un compte autorisé et un jeton de lecture des packages. Le dossier temporaire isole les identifiants du TP.

```bash
minikube start --driver=docker --memory=6000
kubectl cluster-info
kubectl get nodes
kubectl apply -f k8s-manifests/namespace.yaml
auth=$(mktemp -d)
docker --config "$auth" login ghcr.io
kubectl -n microservices-lab create secret generic ghcr --type=kubernetes.io/dockerconfigjson --from-file=.dockerconfigjson="$auth/config.json"
docker --config "$auth" logout ghcr.io
kubectl apply -f k8s-manifests/config.yaml
kubectl apply -f k8s-manifests/
kubectl -n microservices-lab get pods,deployments,services
```

Le NodePort 30081 expose uniquement les utilisateurs. Ouvrir l’URL donnée par `minikube service user-service-gateway -n microservices-lab --url` et ajouter `/users`.

![Réponse du service utilisateur](captures/users.png)

## Tests de résilience

Le [script de test](test.sh) vérifie les appels DNS depuis un Pod temporaire et crée une commande pour l’utilisateur 1 et le produit 1. Les données de démonstration sont identiques au démarrage. Les nouvelles écritures restent propres à chaque Pod et disparaissent lors de son remplacement.

```bash
k() { kubectl -n microservices-lab "$@"; }
k scale deployment product-service --replicas=4
k rollout status deployment/product-service
k get deployments
k scale deployment product-service --replicas=1
k rollout status deployment/product-service
k delete pod "$(k get pods -l app=user-service -o jsonpath='{.items[0].metadata.name}')"
k rollout status deployment/user-service
k get pods -l app=user-service
```

Le test attend les destinations prêtes du Service et autorise des tentatives supplémentaires pendant les transitions. La dernière liste des images inclut aussi un ancien Pod 1.1 en cours de retrait. Les deux réplicas 1.0 sont prêts et la route de contrôle répond en 1.0.

Comparer les identifiants [avant](captures/avant.txt) et [après](captures/apres.txt) la suppression. Le ReplicaSet rétablit deux Pods utilisateur.

## Mise à jour et rollback

```bash
k set image deployment/user-service user-service=ghcr.io/ilhamayouchi/tp17devops/user-service:1.1
k rollout status deployment/user-service
k rollout undo deployment/user-service
k rollout status deployment/user-service
k rollout history deployment/user-service
```

La route `/demo/rollback` simule une erreur HTTP 500 en version 1.1. Le script vérifie cette erreur avant de déclencher le retour à la version 1.0. La route `/users` reste indépendante de cette simulation.

| Mise à jour | Après rollback |
| --- | --- |
| ![Version 1.1](captures/version.png) | ![Version 1.0](captures/rollback.png) |

[Exécution Minikube](https://github.com/ilhamayouchi/tp17devops/actions/runs/52316044070) · [Résultats](captures/tests.txt) · [Logs](captures/logs.txt) · [Événements](captures/events.txt) · [Deployment](captures/deployment.txt)

Après le TP, `kubectl delete namespace microservices-lab` supprime les ressources du namespace, y compris le secret de lecture.
