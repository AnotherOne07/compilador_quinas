module Main where

import System.IO (hFlush, stdout)

-- Funcoes matematicas predefinidas da linguagem Quinas
fn_Seno :: Double -> Double
fn_Seno x = sin x

fn_Cosseno :: Double -> Double
fn_Cosseno x = cos x

fn_Tangente :: Double -> Double
fn_Tangente x = tan x

fn_Logaritmo :: Double -> Double
fn_Logaritmo x = logBase 10 x

-- Operadores auxiliares de divisao inteira e resto
divInt :: Double -> Double -> Double
divInt a b = fromIntegral (quot (truncate a :: Integer) (truncate b :: Integer))

restoInt :: Double -> Double -> Double
restoInt a b = fromIntegral (rem (truncate a :: Integer) (truncate b :: Integer))

-- Auxiliares de entrada e saida no console
lerNumero :: String -> IO Double
lerNumero nome = do
  putStr (nome ++ " (numero): ")
  hFlush stdout
  linha <- getLine
  return (read (map (\c -> if c == ',' then '.' else c) linha) :: Double)

lerBooleano :: String -> IO Bool
lerBooleano nome = do
  putStr (nome ++ " (booleano V/F): ")
  hFlush stdout
  linha <- getLine
  return (linha == "V" || linha == "v" || linha == "True")

formatarBooleano :: Bool -> String
formatarBooleano True = "V"
formatarBooleano False = "F"

-- Funcoes traduzidas do programa Quinas
fn_TesteOcultamento :: Double -> Double
fn_TesteOcultamento var_base = (let const_FATOR = (10.0 :: Double) in (((let const_FATOR = (True :: Bool) in (if const_FATOR then 5.0 else 0.0)) + const_FATOR) + var_base))

fn_Principal :: Double
fn_Principal = (fn_TesteOcultamento (2.5))

-- Ponto de entrada (++)
main :: IO ()
main = print fn_Principal
