from gtts import gTTS
import os

frases = [
    "Cara, acabei de passar no mercado e paguei uns 85 reais nas compras da semana.",
    "Hoje de manhã eu comprei um livro da Chimamanda na livraria, deu 55 reais no total.",
    "Gastei 15 reais no café perto do instituto agora há pouco.",
    "Paguei 120 reais na loja de informática pra pegar aquele mouse novo pro meu setup.",
    "Deu ruim, precisei ir na farmácia ontem à noite e o remédio me custou 30 reais."
]

# Essa linha é a que previne o seu erro!
os.makedirs("audio", exist_ok=True)

for i, texto in enumerate(frases, start=1):
    tts = gTTS(text=texto, lang='pt', slow=False)
    nome_arquivo = f"audio/teste_transcricao_0{i}.mp3"
    tts.save(nome_arquivo)
    print(f"Arquivo salvo: {nome_arquivo}")

print("Todos os áudios foram gerados com sucesso!")